package rojatech.simpleapp.security;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.jayway.jsonpath.JsonPath;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
    properties = {
      "app.security.user.username=test-user",
      "app.security.user.password=test-password"
    })
@AutoConfigureMockMvc
class CsrfTokenFlowTests {

  @Autowired private MockMvc mockMvc;

  @Test
  void returnsAnAuthenticatedNonCacheableCsrfToken() throws Exception {
    mockMvc
        .perform(get("/csrf").with(httpBasic("test-user", "test-password")))
        .andExpect(status().isOk())
        .andExpect(header().string("Cache-Control", "no-store"))
        .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"))
        .andExpect(jsonPath("$.parameterName").value("_csrf"))
        .andExpect(jsonPath("$.token").isNotEmpty());
  }

  @Test
  void requiresAuthenticationToRetrieveTheToken() throws Exception {
    mockMvc.perform(get("/csrf")).andExpect(status().isUnauthorized());
  }

  @Test
  void acceptsCustomerCreationWithTokenAndSessionFromCsrfEndpoint() throws Exception {
    MvcResult csrfResult =
        mockMvc
            .perform(get("/csrf").with(httpBasic("test-user", "test-password")))
            .andExpect(status().isOk())
            .andReturn();

    MockHttpSession session = (MockHttpSession) csrfResult.getRequest().getSession(false);
    assertNotNull(session);
    String body = csrfResult.getResponse().getContentAsString();
    String headerName = JsonPath.read(body, "$.headerName");
    String token = JsonPath.read(body, "$.token");
    String email = "csrf-" + UUID.randomUUID() + "@example.com";

    mockMvc
        .perform(
            post("/api/v1/customers")
                .session(session)
                .with(httpBasic("test-user", "test-password"))
                .header(headerName, token)
                .contentType("application/json")
                .content("{\"name\":\"Ada Lovelace\",\"email\":\"" + email + "\"}"))
        .andExpect(status().isCreated());
  }

  @Test
  void rejectsCustomerCreationWithInvalidCsrfToken() throws Exception {
    mockMvc
        .perform(
            post("/api/v1/customers")
                .with(httpBasic("test-user", "test-password"))
                .header("X-CSRF-TOKEN", "invalid-token")
                .contentType("application/json")
                .content("{\"name\":\"Ada Lovelace\",\"email\":\"csrf@example.com\"}"))
        .andExpect(status().isForbidden());
  }
}
