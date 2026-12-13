package dev.quality.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.Locale;
import java.util.Properties;

/** Configuration precedence is JVM property, environment variable, then file. */
public final class ConfigReader {
    private final Properties values = new Properties();
    private final String env = System.getProperty("env", "qa");

    public ConfigReader() {
        if (!env.matches("qa|staging|prod")) {
            throw new IllegalArgumentException("Expected env=qa, staging or prod");
        }
        String resource = "/config/" + env + ".properties";
        try (InputStream in = getClass().getResourceAsStream(resource)) {
            if (in == null) throw new IllegalStateException("Missing " + resource);
            values.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String get(String key) {
        String name = "BDD_" + key.toUpperCase(Locale.ROOT).replace('.', '_');
        String fallback = System.getenv().getOrDefault(name, values.getProperty(key, ""));
        return System.getProperty(key, fallback);
    }

    public String required(String key) {
        String value = get(key);
        if (value.isBlank()) throw new IllegalArgumentException("Missing " + key + " for " + env);
        return value;
    }

    public boolean flag(String key) {
        return switch (required(key).toLowerCase(Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException(key + " must be true or false");
        };
    }

    public int timeout() {
        int seconds = Integer.parseInt(required("timeout.seconds"));
        if (seconds < 1 || seconds > 600) throw new IllegalArgumentException("Invalid timeout.seconds");
        return seconds;
    }

    public boolean local() {
        if (!flag("fixture")) return false;
        if (!env.equals("qa") || !get("ui.url").isBlank() || !get("api.url").isBlank()) {
            throw new IllegalStateException("For external targets set fixture=false and configure URLs");
        }
        return true;
    }

    public String endpoint(String key) {
        URI uri;
        try {
            uri = URI.create(required(key));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid or missing URL for " + key);
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException(key + " must be an HTTPS base URL without secrets");
        }
        return uri.toString().replaceFirst("/+$", "");
    }

    public void requireWritesAllowed() {
        if (env.equals("prod") && !flag("allow.prod.writes")) {
            throw new IllegalStateException("Production API mutations are disabled");
        }
    }
}
