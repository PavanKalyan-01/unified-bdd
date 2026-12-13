package dev.quality.data;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.quality.api.model.CreateUser;
import net.datafaker.Faker;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Locale;
import java.util.UUID;

public final class TestData {
    private static final ObjectMapper JSON = new ObjectMapper();
    private record Template(String prefix, String domain) {}

    private TestData() {}

    public static <T> T read(String resource, Class<T> type) {
        try (InputStream in = TestData.class.getResourceAsStream("/data/" + resource)) {
            if (in == null) throw new IllegalArgumentException("Missing data/" + resource);
            if (resource.endsWith(".json")) return JSON.readValue(in, type);
            if (resource.endsWith(".yaml") || resource.endsWith(".yml")) {
                Object data = new Yaml(new SafeConstructor(new LoaderOptions())).load(in);
                return JSON.convertValue(data, type);
            }
            throw new IllegalArgumentException("Expected JSON or YAML");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static CreateUser uniqueUser() {
        Template t = read("user.json", Template.class);
        String email = t.prefix() + "-" + UUID.randomUUID() + "@" + t.domain();
        return new CreateUser(new Faker(Locale.ENGLISH).name().fullName(), email, UUID.randomUUID().toString());
    }
}
