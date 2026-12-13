package dev.quality.fixture;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.quality.api.model.CreateUser;
import dev.quality.api.model.User;
import dev.quality.data.TestData;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static java.nio.charset.StandardCharsets.UTF_8;

/** Disposable loopback application. Each scenario owns a separate port and account store. */
public final class DemoServer implements AutoCloseable {
    private static final String USERS = "/v1/users";
    private static final ObjectMapper JSON = new ObjectMapper();
    private final Map<String, CreateUser> accounts = new ConcurrentHashMap<>();
    private final String token = UUID.randomUUID().toString();
    private final CreateUser seed = TestData.uniqueUser();
    private final HttpServer server;

    public DemoServer() throws IOException {
        accounts.put(UUID.randomUUID().toString(), seed);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/login", this::login);
        server.createContext(USERS, this::users);
        server.start();
    }

    public String url() {
        InetSocketAddress address = server.getAddress();
        try {
            return new URI("http", null, address.getHostString(), address.getPort(),
                null, null, null).toString();
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e);
        }
    }

    public String token() { return token; }
    public CreateUser seed() { return seed; }

    private void users(HttpExchange x) throws IOException {
        try {
            if (!("Bearer " + token).equals(x.getRequestHeaders().getFirst("Authorization"))) {
                send(x, 401, "application/json", "{}");
                return;
            }
            String path = x.getRequestURI().getPath();
            String method = x.getRequestMethod();
            if (path.equals(USERS) && method.equals("POST")) {
                save(x, UUID.randomUUID().toString(), 201);
                return;
            }
            String id = path.startsWith(USERS + "/") ? path.substring(USERS.length() + 1) : "";
            CreateUser account = accounts.get(id);
            if (account == null) {
                send(x, 404, "application/json", "{}");
                return;
            }
            switch (method) {
                case "GET" -> profile(x, 200, id, account);
                case "PUT" -> save(x, id, 200);
                case "DELETE" -> {
                    accounts.remove(id);
                    x.sendResponseHeaders(204, -1);
                }
                default -> send(x, 405, "application/json", "{}");
            }
        } finally {
            x.close();
        }
    }

    private void save(HttpExchange x, String id, int status) throws IOException {
        CreateUser account;
        try {
            account = JSON.readValue(x.getRequestBody(), CreateUser.class);
            if (account == null || account.email() == null || account.password() == null
                    || account.name() == null) throw new IllegalArgumentException();
        } catch (IOException | IllegalArgumentException invalid) {
            send(x, 400, "application/json", "{}");
            return;
        }
        accounts.put(id, account);
        profile(x, status, id, account);
    }

    private void profile(HttpExchange x, int status, String id, CreateUser account) throws IOException {
        User user = new User(id, account.name(), account.email());
        send(x, status, "application/json", JSON.writeValueAsString(user));
    }

    private void login(HttpExchange x) throws IOException {
        try {
            if (x.getRequestMethod().equals("GET")) {
                send(x, 200, "text/html", """
                    <!doctype html><title>Account login</title>
                    <h1>Sign in</h1>
                    <form method="post">
                      <label>Email <input id="email" type="email" name="email" required></label>
                      <label>Password <input id="password" type="password" name="password" required></label>
                      <button id="login" type="submit">Sign in</button>
                    </form>
                    """);
                return;
            }
            if (!x.getRequestMethod().equals("POST")) {
                send(x, 405, "text/plain", "Method not allowed");
                return;
            }
            Map<String, String> form = new HashMap<>();
            for (String field : new String(x.getRequestBody().readAllBytes(), UTF_8).split("&")) {
                String[] pair = field.split("=", 2);
                if (pair.length == 2) form.put(pair[0], URLDecoder.decode(pair[1], UTF_8));
            }
            for (var entry : accounts.entrySet()) {
                CreateUser user = entry.getValue();
                if (user.email().equals(form.get("email")) && user.password().equals(form.get("password"))) {
                    send(x, 200, "text/html", """
                        <!doctype html><title>Dashboard</title>
                        <h1 id="dashboard">Dashboard</h1>
                        <p id="profile-name">%s</p>
                        <p id="profile-email">%s</p>
                        <p id="profile-id">%s</p>
                        """.formatted(html(user.name()), html(user.email()), entry.getKey()));
                    return;
                }
            }
            send(x, 401, "text/html", "<h1>Invalid login</h1>");
        } finally {
            x.close();
        }
    }

    private static String html(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static void send(HttpExchange x, int status, String type, String body) throws IOException {
        byte[] bytes = body.getBytes(UTF_8);
        x.getResponseHeaders().set("Content-Type", type + "; charset=UTF-8");
        x.getResponseHeaders().set("Cache-Control", "no-store");
        x.sendResponseHeaders(status, bytes.length);
        x.getResponseBody().write(bytes);
    }

    @Override public void close() { server.stop(0); }
}
