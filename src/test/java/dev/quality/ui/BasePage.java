package dev.quality.ui;

import dev.quality.config.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.MoveTargetOutOfBoundsException;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Objects;

public abstract class BasePage {
    protected final WebDriver driver;
    private final WebDriverWait wait;

    protected BasePage(ConfigReader config) {
        driver = Objects.requireNonNull(DriverFactory.current(), "Missing @ui or @e2e");
        wait = new WebDriverWait(driver, Duration.ofSeconds(config.timeout()));
        wait.ignoring(StaleElementReferenceException.class);
    }

    protected WebElement visible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected WebElement clickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    protected void waitUntilGone(By locator) {
        wait.until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    protected void type(By locator, String text) {
        wait.until(d -> {
            WebElement input = d.findElement(locator);
            if (!input.isDisplayed() || !input.isEnabled()) return false;
            try {
                input.clear();
                input.sendKeys(text);
                return true;
            } catch (MoveTargetOutOfBoundsException e) {
                center(input);
                return false;
            }
        });
    }

    protected void click(By locator) {
        wait.until(d -> {
            WebElement target = ExpectedConditions.elementToBeClickable(locator).apply(d);
            if (target == null) return false;
            try {
                target.click();
                return true;
            } catch (ElementClickInterceptedException | MoveTargetOutOfBoundsException e) {
                // Retry a native click after scrolling. Never click through a real overlay.
                center(target);
                return false;
            }
        });
    }

    protected String text(By locator) { return visible(locator).getText(); }

    protected void center(WebElement element) {
        ((JavascriptExecutor) driver).executeScript(
            "arguments[0].scrollIntoView({block:'center', inline:'center'})", element);
    }
}
