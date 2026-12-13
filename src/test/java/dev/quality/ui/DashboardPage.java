package dev.quality.ui;

import dev.quality.config.ConfigReader;
import org.openqa.selenium.By;

public final class DashboardPage extends BasePage {
    private static final By HEADING = By.id("dashboard");
    private static final By NAME = By.id("profile-name");
    private static final By EMAIL = By.id("profile-email");
    private static final By ID = By.id("profile-id");

    public DashboardPage(ConfigReader config) { super(config); }

    public String heading() { return text(HEADING); }
    public String name() { return text(NAME); }
    public String email() { return text(EMAIL); }
    public String id() { return text(ID); }
}
