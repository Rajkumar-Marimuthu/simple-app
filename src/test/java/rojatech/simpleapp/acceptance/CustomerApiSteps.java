package rojatech.simpleapp.acceptance;

import java.util.Locale;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.web.server.LocalServerPort;

import com.jayway.jsonpath.JsonPath;

import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CustomerApiSteps {

  @Autowired private CustomerApiScenarioState state;

  @LocalServerPort private int port;

  @Value("${app.security.user.username}")
  private String username;

  @Value("${app.security.user.password}")
  private String password;

  @Before
  public void initializeScenario() {
    state.initialize(port, username, password);
  }

  @Given("a customer with a unique email")
  public void aCustomerWithUniqueEmail() {
    state.createUniqueEmail();
  }

  @When("I create the customer")
  public void iCreateTheCustomer() throws Exception {
    fetchCsrfToken();
    postCustomer(state.email(), state.csrfHeaderName(), state.csrfToken());
  }

  @Then("the customer is created successfully")
  public void theCustomerIsCreatedSuccessfully() {
    assertEquals(201, state.response().statusCode());
    assertTrue(contentType().startsWith("application/json"));
    state.customerId(JsonPath.read(state.response().body(), "$.id"));
    UUID.fromString(state.customerId());
    assertTrue(
        state
            .response()
            .headers()
            .firstValue("Location")
            .orElseThrow()
            .endsWith(state.customerId()));
  }

  @When("I retrieve that customer")
  public void iRetrieveThatCustomer() throws Exception {
    state.sendGet("/api/v1/customers/" + state.customerId());
  }

  @Then("the retrieved customer has the requested email")
  public void theRetrievedCustomerHasTheRequestedEmail() {
    assertEquals(200, state.response().statusCode());
    assertEquals(state.customerId(), JsonPath.read(state.response().body(), "$.id"));
    assertEquals(state.email(), JsonPath.read(state.response().body(), "$.email"));
  }

  @When("another customer is created with the same email in different casing and with spaces")
  public void anotherCustomerIsCreatedWithDuplicateEmail() throws Exception {
    fetchCsrfToken();
    String duplicateEmail = "  " + state.email().toUpperCase(Locale.ROOT) + "  ";
    postCustomer(duplicateEmail, state.csrfHeaderName(), state.csrfToken());
  }

  @Then("the duplicate customer request is rejected as a conflict")
  public void theDuplicateCustomerRequestIsRejectedAsConflict() {
    assertEquals(409, state.response().statusCode());
    assertTrue(contentType().startsWith("application/problem+json"));
  }

  @When("I request a CSRF token")
  public void iRequestACsrfToken() throws Exception {
    requestCsrfToken();
  }

  @Then("the token response is successful and not cacheable")
  public void theTokenResponseIsSuccessfulAndNotCacheable() {
    assertEquals(200, state.response().statusCode());
    assertEquals("no-store", state.response().headers().firstValue("Cache-Control").orElse(""));
    assertEquals("X-CSRF-TOKEN", state.csrfHeaderName());
    assertNotNull(state.csrfToken());
    assertFalse(state.csrfToken().isBlank());
  }

  @When("I submit the customer using that token and session")
  public void iSubmitCustomerUsingThatTokenAndSession() throws Exception {
    postCustomer(state.email(), state.csrfHeaderName(), state.csrfToken());
  }

  private void fetchCsrfToken() throws Exception {
    requestCsrfToken();
    assertEquals(200, state.response().statusCode());
  }

  private void requestCsrfToken() throws Exception {
    state.sendGet("/csrf");
    if (state.response().statusCode() == 200) {
      state.csrfHeaderName(JsonPath.read(state.response().body(), "$.headerName"));
      state.csrfToken(JsonPath.read(state.response().body(), "$.token"));
    }
  }

  private void postCustomer(String email, String csrfHeader, String token) throws Exception {
    String request =
        "{\"name\":\"Ada Lovelace\",\"email\":\"" + email.replace("\"", "\\\"") + "\"}";
    state.sendJsonPost("/api/v1/customers", request, csrfHeader, token);
  }

  private String contentType() {
    return state.response().headers().firstValue("Content-Type").orElse("");
  }
}
