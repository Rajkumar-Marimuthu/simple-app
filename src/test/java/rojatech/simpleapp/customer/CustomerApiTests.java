package rojatech.simpleapp.customer;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

import rojatech.simpleapp.api.generated.CustomersApi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
    properties = {
      "app.security.user.username=test-user",
      "app.security.user.password=test-password"
    })
@AutoConfigureMockMvc
class CustomerApiTests {

  @Autowired private MockMvc mockMvc;

  @Autowired private CustomersApi customersApi;

  @Test
  void generatedApiInterfaceIsRegistered() {
    assertNotNull(customersApi);
  }

  @Test
  void createsAndRetrievesCustomer() throws Exception {
    String email = "Ada-" + UUID.randomUUID() + "@Example.com";
    MvcResult createResult =
        mockMvc
            .perform(createCustomer(" Ada Lovelace ", " " + email + " "))
            .andExpect(status().isCreated())
            .andExpect(header().exists("Location"))
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.name").value("Ada Lovelace"))
            .andExpect(jsonPath("$.email").value(email))
            .andReturn();

    UUID customerId =
        UUID.fromString(JsonPath.read(createResult.getResponse().getContentAsString(), "$.id"));
    assertTrue(createResult.getResponse().getHeader("Location").endsWith(customerId.toString()));

    mockMvc
        .perform(
            get("/api/v1/customers/{customerId}", customerId)
                .with(httpBasic("test-user", "test-password")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(customerId.toString()))
        .andExpect(jsonPath("$.name").value("Ada Lovelace"))
        .andExpect(jsonPath("$.email").value(email));
  }

  @Test
  void rejectsInvalidCustomerInputWithProblemDetails() throws Exception {
    mockMvc
        .perform(createCustomer(" ", "not-an-email"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.title").value("Bad Request"))
        .andExpect(jsonPath("$.detail").exists());
  }

  @Test
  void rejectsMissingRequiredCustomerFieldsWithProblemDetails() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/customers")
                .with(httpBasic("test-user", "test-password"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.detail").exists());
  }

  @Test
  void returnsNotFoundProblemForUnknownCustomer() throws Exception {
    mockMvc
        .perform(
            get("/api/v1/customers/{customerId}", UUID.randomUUID())
                .with(httpBasic("test-user", "test-password")))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(404))
        .andExpect(jsonPath("$.title").value("Not Found"));
  }

  @Test
  void rejectsMalformedCustomerId() throws Exception {
    mockMvc
        .perform(get("/api/v1/customers/not-a-uuid").with(httpBasic("test-user", "test-password")))
        .andExpect(status().isBadRequest())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(400));
  }

  @Test
  void rejectsDuplicateEmailIgnoringCaseAndWhitespace() throws Exception {
    String email = "Case-" + UUID.randomUUID() + "@Example.com";
    mockMvc.perform(createCustomer("First Customer", email)).andExpect(status().isCreated());

    mockMvc
        .perform(createCustomer("Second Customer", "  " + email.toLowerCase() + "  "))
        .andExpect(status().isConflict())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(409))
        .andExpect(jsonPath("$.detail").value("A customer with this email already exists."));
  }

  @Test
  void requiresAuthenticationForCustomerApi() throws Exception {
    MvcResult result =
        mockMvc
            .perform(get("/api/v1/customers/{customerId}", UUID.randomUUID()))
            .andExpect(status().isUnauthorized())
            .andReturn();

    assertTrue(result.getResponse().getContentType().startsWith("application/problem+json"));
    String body = result.getResponse().getContentAsString();
    assertEquals(401, ((Number) JsonPath.read(body, "$.status")).intValue());
    assertFalse(body.contains("\"password\""));
  }

  @Test
  void requiresCsrfForCustomerCreation() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/customers")
                .with(httpBasic("test-user", "test-password"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Ada Lovelace\",\"email\":\"ada@example.com\"}"))
        .andExpect(status().isForbidden())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.status").value(403));
  }

  private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder createCustomer(
      String name, String email) throws Exception {
    return post("/api/v1/customers")
        .with(httpBasic("test-user", "test-password"))
        .with(csrf())
        .contentType(MediaType.APPLICATION_JSON)
        .content("{\"name\":\"" + name + "\",\"email\":\"" + email + "\"}");
  }
}
