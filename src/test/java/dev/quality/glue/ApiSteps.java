package dev.quality.glue;

import dev.quality.api.model.User;
import dev.quality.context.ScenarioContext;
import dev.quality.context.TestContext;
import dev.quality.data.TestData;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;

public final class ApiSteps {
    private final TestContext context;

    public ApiSteps(TestContext context) { this.context = context; }

    @Given("I create a unique user through the API")
    public void create() {
        ScenarioContext state = context.get();
        state.account = TestData.uniqueUser();
        Response result = state.users.create(state.account);
        assertEquals(result.statusCode(), 201, "Create user");
        // Register cleanup before validating the other fields.
        state.userId = result.jsonPath().getString("id");
        assertNotNull(state.userId, "Missing created ID");
        state.cleanupPending = true;
        verifyProfile(state);
    }

    @When("I fetch the new user by ID")
    public void fetch() {
        ScenarioContext state = context.get();
        assertEquals(state.users.fetch(state.userId).statusCode(), 200, "Fetch user");
    }

    @Then("the response matches the user schema and the original profile")
    public void verify() {
        verifyProfile(context.get());
    }

    private void verifyProfile(ScenarioContext state) {
        Response result = state.users.lastResponse();
        result.then().body(matchesJsonSchemaInClasspath("schemas/user.json"));
        User user = result.as(User.class);
        assertEquals(user, new User(state.userId, state.account.name(), state.account.email()));
    }

    @When("I delete the new user through the API")
    public void delete() {
        ScenarioContext state = context.get();
        assertEquals(state.users.remove(state.userId).statusCode(), 204, "Delete user");
    }

    @Then("the user can no longer be fetched")
    public void deleted() {
        ScenarioContext state = context.get();
        assertEquals(state.users.fetch(state.userId).statusCode(), 404, "Fetch deleted user");
        state.cleanupPending = false;
    }
}
