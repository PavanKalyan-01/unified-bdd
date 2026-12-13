package dev.quality.api;

import dev.quality.config.ConfigReader;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.ObjectMapperConfig;
import io.restassured.config.RedirectConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.mapper.ObjectMapperType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

public abstract class BaseApiClient implements AutoCloseable {
    private final ThreadLocal<RequestSpecification> template = new ThreadLocal<>();
    private final ThreadLocal<Response> last = new ThreadLocal<>();
    private final ConfigReader config;
    private final ExchangeFilter trace = new ExchangeFilter();

    protected BaseApiClient(ConfigReader config, String baseUri, String token) {
        this.config = config;
        int ms = config.timeout() * 1000;
        RestAssuredConfig settings = RestAssuredConfig.config()
            .redirect(RedirectConfig.redirectConfig().followRedirects(false))
            .objectMapperConfig(ObjectMapperConfig.objectMapperConfig()
                .defaultObjectMapperType(ObjectMapperType.JACKSON_2))
            .httpClient(HttpClientConfig.httpClientConfig()
                .setParam("http.connection.timeout", ms)
                .setParam("http.socket.timeout", ms));
        RequestSpecBuilder builder = new RequestSpecBuilder()
            .setBaseUri(baseUri).setConfig(settings)
            .setContentType(ContentType.JSON).setAccept(ContentType.JSON)
            .addFilter(trace);
        if (!token.isBlank()) builder.addHeader("Authorization", "Bearer " + token);
        template.set(builder.build());
    }

    private RequestSpecification request() {
        last.remove();
        if (template.get() == null) throw new IllegalStateException("No API session on this worker");
        // Merge the template into a fresh request so bodies cannot leak across calls.
        return given().spec(template.get());
    }

    protected Response get(String path) {
        return remember(request().get(path));
    }

    protected Response post(String path, Object body) {
        config.requireWritesAllowed();
        return remember(request().body(body).post(path));
    }

    protected Response put(String path, Object body) {
        config.requireWritesAllowed();
        return remember(request().body(body).put(path));
    }

    protected Response delete(String path) {
        config.requireWritesAllowed();
        return remember(request().delete(path));
    }

    private Response remember(Response response) {
        last.set(response);
        return response;
    }

    public Response lastResponse() {
        if (last.get() == null) throw new IllegalStateException("No API response");
        return last.get();
    }

    public String diagnostics() { return trace.report(); }

    @Override
    public void close() {
        template.remove();
        last.remove();
    }
}
