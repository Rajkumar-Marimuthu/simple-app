package rojatech.simpleapp.documentation;

import java.io.InputStream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
    properties = {
      "app.security.user.username=test-user",
      "app.security.user.password=test-password"
    })
@AutoConfigureMockMvc
class OpenApiDocumentationTests {

  @Autowired private MockMvc mockMvc;

  @Test
  void servesTheCanonicalOpenApiSpecAsYaml() throws Exception {
    byte[] expectedSpec;
    try (InputStream input =
        new ClassPathResource("openapi/customer-api-v1.yaml").getInputStream()) {
      expectedSpec = input.readAllBytes();
    }

    mockMvc
        .perform(get("/v3/api-docs.yaml").with(httpBasic("test-user", "test-password")))
        .andExpect(status().isOk())
        .andExpect(content().contentTypeCompatibleWith(MediaType.valueOf("application/yaml")))
        .andExpect(content().bytes(expectedSpec));
  }

  @Test
  void swaggerUiLoadsTheCanonicalSpec() throws Exception {
    mockMvc
        .perform(get("/swagger-ui/index.html").with(httpBasic("test-user", "test-password")))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/v3/api-docs/swagger-config").with(httpBasic("test-user", "test-password")))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("/v3/api-docs.yaml")));
  }

  @Test
  void documentationEndpointsRejectInvalidCredentials() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs.yaml").with(httpBasic("test-user", "wrong-password")))
        .andExpect(status().isUnauthorized());

    mockMvc
        .perform(get("/swagger-ui/index.html").with(httpBasic("test-user", "wrong-password")))
        .andExpect(status().isUnauthorized());

    mockMvc
        .perform(get("/v3/api-docs/swagger-config").with(httpBasic("test-user", "wrong-password")))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void doesNotExposeSpringdocsGeneratedContract() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs").with(httpBasic("test-user", "test-password")))
        .andExpect(status().isNotFound());
  }
}
