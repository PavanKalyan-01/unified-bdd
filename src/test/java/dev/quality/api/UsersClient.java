package dev.quality.api;

import dev.quality.api.model.CreateUser;
import dev.quality.config.ConfigReader;
import io.restassured.response.Response;

public final class UsersClient extends BaseApiClient {
    private static final String USERS = "/v1/users";

    public UsersClient(ConfigReader config, String uri, String token) {
        super(config, uri, token);
    }

    public Response create(CreateUser user) { return post(USERS, user); }
    public Response fetch(String id) { return get(path(id)); }
    public Response replace(String id, CreateUser user) { return put(path(id), user); }
    public Response remove(String id) { return delete(path(id)); }

    private static String path(String id) {
        if (id == null || !id.matches("[A-Za-z0-9_-]{1,80}")) {
            throw new IllegalArgumentException("Invalid user identifier");
        }
        return USERS + "/" + id;
    }
}
