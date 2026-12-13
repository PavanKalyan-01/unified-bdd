package dev.quality.runner;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.annotations.DataProvider;

@CucumberOptions(
    features = "classpath:features",
    glue = "dev.quality.glue",
    tags = "not @ignore",
    monochrome = true,
    plugin = {
        "pretty",
        "json:target/cucumber/results.json",
        "html:target/cucumber/report.html",
        "com.aventstack.extentreports.cucumber.adapter.ExtentCucumberAdapter:"
    }
)
public final class TestRunner extends AbstractTestNGCucumberTests {
    @Override
    @DataProvider(parallel = true)
    public Object[][] scenarios() {
        Object[][] rows = super.scenarios();
        if (rows.length == 0) {
            throw new IllegalStateException("No matching scenarios. Check cucumber.filter.tags.");
        }
        return rows;
    }
}
