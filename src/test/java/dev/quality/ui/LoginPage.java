package dev.quality.ui;

import dev.quality.config.ConfigReader;
import org.openqa.selenium.By;

public final class LoginPage extends BasePage {
    private static final By EMAIL = By.id("email");
    private static final By PASSWORD = By.id("password");
    private static final By LOGIN = By.id("login");

    public LoginPage(ConfigReader config) { super(config); }

    public void signIn(String baseUrl, String email, String password) {
        driver.get(baseUrl + "/login");
        type(EMAIL, email);
        type(PASSWORD, password);
        click(LOGIN);
    }
}
