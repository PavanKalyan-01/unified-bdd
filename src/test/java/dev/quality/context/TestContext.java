package dev.quality.context;

import java.io.IOException;
import java.util.Objects;

/** Constructor-injected into all glue classes. Never pass state to another worker. */
public final class TestContext implements AutoCloseable {
    private final ThreadLocal<ScenarioContext> state = new ThreadLocal<>();

    public void open() throws IOException {
        if (state.get() != null) throw new IllegalStateException("Scenario already active");
        state.set(new ScenarioContext());
    }

    public ScenarioContext current() { return state.get(); }

    public ScenarioContext get() {
        return Objects.requireNonNull(current(), "Scenario has not started");
    }

    @Override public void close() {
        try {
            if (current() != null) current().close();
        } finally {
            state.remove();
        }
    }
}
