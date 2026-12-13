package dev.quality.ui;

import dev.quality.config.ConfigReader;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

import java.time.Duration;
import java.util.Locale;

public final class DriverFactory {
    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private DriverFactory() {}

    public static void start(ConfigReader config) {
        if (current() != null) throw new IllegalStateException("Browser already started");
        boolean headless = config.flag("headless");
        // With no explicit driver path the Selenium bindings use Selenium Manager.
        WebDriver driver = switch (config.required("browser").toLowerCase(Locale.ROOT)) {
            case "chrome" -> {
                ChromeOptions options = new ChromeOptions();
                options.addArguments("--window-size=1440,1000");
                if (headless) options.addArguments("--headless=new");
                if (!config.get("chrome.binary").isBlank()) options.setBinary(config.get("chrome.binary"));
                yield new ChromeDriver(options);
            }
            case "firefox" -> {
                FirefoxOptions options = new FirefoxOptions();
                if (headless) options.addArguments("-headless");
                yield new FirefoxDriver(options);
            }
            default -> throw new IllegalArgumentException("Expected browser=chrome or firefox");
        };
        DRIVER.set(driver);
        driver.manage().timeouts().implicitlyWait(Duration.ZERO)
              .pageLoadTimeout(Duration.ofSeconds(config.timeout()));
    }

    public static WebDriver current() { return DRIVER.get(); }

    public static void quit() {
        try {
            if (current() != null) current().quit();
        } finally {
            DRIVER.remove();
        }
    }
}
