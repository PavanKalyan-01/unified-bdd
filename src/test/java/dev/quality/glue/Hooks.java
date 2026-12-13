package dev.quality.glue;

import dev.quality.context.ScenarioContext;
import dev.quality.context.TestContext;
import dev.quality.ui.DriverFactory;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.ThreadContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.io.IOException;

public final class Hooks {
    private static final Logger LOG = LogManager.getLogger(Hooks.class);
    private final TestContext context;

    public Hooks(TestContext context) { this.context = context; }

    @Before(order = 0)
    public void open(Scenario scenario) throws IOException {
        ThreadContext.put("scenario", scenario.getId());
        LOG.info("Starting {}", scenario.getName());
        context.open();
    }

    @Before(value = "@api or @e2e", order = 10)
    public void api() { context.get().startApi(); }

    @Before(value = "@ui or @e2e", order = 20)
    public void ui() {
        context.get().startUi();
        DriverFactory.start(context.get().config);
    }

    // After hooks execute in descending order. Cleanup preserves earlier exchanges.
    @After(value = "@api or @e2e", order = 40)
    public void cleanup() {
        ScenarioContext state = context.current();
        if (state == null || !state.cleanupPending) return;
        int status = state.users.remove(state.userId).statusCode();
        if (status != 204 && status != 404) throw new AssertionError("Cleanup returned HTTP " + status);
        state.cleanupPending = false;
        LOG.info("Scenario-created user cleanup completed");
    }

    @After(value = "@ui or @e2e", order = 30)
    public void screenshot(Scenario scenario) {
        if (!scenario.isFailed() || !(DriverFactory.current() instanceof TakesScreenshot camera)) return;
        try {
            scenario.attach(camera.getScreenshotAs(OutputType.BYTES), "image/png", "Failed UI");
        } catch (RuntimeException e) {
            LOG.warn("Screenshot unavailable ({})", e.getClass().getSimpleName());
        }
    }

    @After(value = "@ui or @e2e", order = 20)
    public void quit() { DriverFactory.quit(); }

    @After(value = "@api or @e2e", order = 10)
    public void attachApi(Scenario scenario) {
        ScenarioContext state = context.current();
        if (!scenario.isFailed() || state == null || state.users == null) return;
        String trace = state.users.diagnostics();
        if (!trace.isEmpty()) {
            scenario.attach(trace, "text/plain", "API request and response history");
            // The Extent adapter embeds images. Use write events to show the text in Spark.
            trace.lines().forEach(scenario::log);
        }
    }

    @After(order = 0)
    public void close(Scenario scenario) {
        try {
            LOG.info("Finished {} ({})", scenario.getName(), scenario.getStatus());
            context.close();
        } finally {
            ThreadContext.remove("scenario");
        }
    }
}
