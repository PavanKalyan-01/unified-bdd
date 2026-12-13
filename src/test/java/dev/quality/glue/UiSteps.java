package dev.quality.glue;

import dev.quality.context.ScenarioContext;
import dev.quality.context.TestContext;
import dev.quality.ui.DashboardPage;
import dev.quality.ui.LoginPage;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.testng.Assert.assertEquals;

public final class UiSteps {
    private final TestContext context;

    public UiSteps(TestContext context) { this.context = context; }

    @Given("I have an existing account")
    public void existing() {
        ScenarioContext state = context.get();
        state.account = state.existingAccount();
    }

    @When("I sign in through the login page")
    public void login() {
        ScenarioContext state = context.get();
        new LoginPage(state.config).signIn(state.uiUrl, state.account.email(), state.account.password());
    }

    @Then("my dashboard displays my email")
    public void email() {
        ScenarioContext state = context.get();
        DashboardPage dashboard = new DashboardPage(state.config);
        assertEquals(dashboard.heading(), "Dashboard", "Dashboard heading mismatch");
        assertEquals(dashboard.email(), state.account.email(), "Dashboard email mismatch");
    }

    @Then("the dashboard shows the provisioned name and ID")
    public void profile() {
        ScenarioContext state = context.get();
        DashboardPage dashboard = new DashboardPage(state.config);
        assertEquals(dashboard.name(), state.account.name(), "Provisioned user name mismatch");
        assertEquals(dashboard.id(), state.userId, "API and UI user IDs differ");
    }
}
