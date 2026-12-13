package dev.quality.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.restassured.filter.Filter;
import io.restassured.filter.FilterContext;
import io.restassured.response.Response;
import io.restassured.specification.FilterableRequestSpecification;
import io.restassured.specification.FilterableResponseSpecification;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Set;

/** One filter per scenario. Omit headers, query strings and arbitrary error text. */
public final class ExchangeFilter implements Filter {
    private static final Logger LOG = LogManager.getLogger(ExchangeFilter.class);
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Set<String> VISIBLE = Set.of("id", "name", "email");
    private final Deque<String> history = new ArrayDeque<>();

    @Override
    public Response filter(FilterableRequestSpecification request,
                           FilterableResponseSpecification response,
                           FilterContext chain) {
        Object body = request.getBody();
        String path = URI.create(request.getURI()).getRawPath();
        recordLine("Request " + request.getMethod() + " " + path + " " + safe(body));
        try {
            Response result = chain.next(request, response);
            recordLine("Response " + result.statusCode() + " " + safe(result.asString()));
            return result;
        } catch (RuntimeException e) {
            recordLine("No response (" + e.getClass().getSimpleName() + ")");
            throw e;
        }
    }

    private void recordLine(String line) {
        if (history.size() >= 16) history.removeFirst();
        history.addLast(line);
        LOG.info("{}", line);
    }

    public String report() {
        return String.join(System.lineSeparator(), history);
    }

    static String safe(Object body) {
        if (body == null || body.toString().isBlank()) return "[empty]";
        try {
            JsonNode root = JSON.readTree(body.toString());
            if (root == null || !root.isObject()) return "[omitted]";
            ObjectNode view = JSON.createObjectNode();
            for (String key : VISIBLE) {
                JsonNode value = root.get(key);
                if (value != null && value.isTextual()) view.put(key, value.asText());
            }
            if (view.size() < root.size()) view.put("_otherFields", "[redacted]");
            String text = view.toString().replace("<", "&lt;").replace(">", "&gt;");
            return text.length() > 2048 ? text.substring(0, 2048) + "..." : text;
        } catch (Exception ignored) {
            return "[unparseable payload omitted]";
        }
    }
}
