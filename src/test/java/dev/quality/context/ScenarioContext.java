package dev.quality.context;

import dev.quality.api.UsersClient;
import dev.quality.api.model.CreateUser;
import dev.quality.config.ConfigReader;
import dev.quality.fixture.DemoServer;

import java.io.IOException;

/** Typed state shared by UI and API glue within one scenario. */
public final class ScenarioContext implements AutoCloseable {
    public final ConfigReader config = new ConfigReader();
    private final DemoServer demo;
    public UsersClient users;
    public String uiUrl;
    public CreateUser account;
    public String userId;
    public boolean cleanupPending;

    public ScenarioContext() throws IOException {
        demo = config.local() ? new DemoServer() : null;
    }

    public void startApi() {
        String uri = demo == null ? config.endpoint("api.url") : demo.url();
        String token = demo == null ? config.get("api.token") : demo.token();
        users = new UsersClient(config, uri, token);
    }

    public void startUi() {
        uiUrl = demo == null ? config.endpoint("ui.url") : demo.url();
    }

    public CreateUser existingAccount() {
        return demo == null
            ? new CreateUser("", config.required("ui.email"), config.required("ui.password"))
            : demo.seed();
    }

    @Override public void close() {
        try {
            if (users != null) users.close();
        } finally {
            if (demo != null) demo.close();
        }
    }
}
