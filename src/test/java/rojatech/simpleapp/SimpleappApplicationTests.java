package rojatech.simpleapp;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
    properties = {
      "app.security.user.username=test-user",
      "app.security.user.password=test-password"
    })
@AutoConfigureMockMvc
class SimpleappApplicationTests {

  @Autowired private UserDetailsService userDetailsService;

  @Autowired private PasswordEncoder passwordEncoder;

  @Autowired private MockMvc mockMvc;

  @Test
  void contextLoads() {}

  @Test
  void userPasswordIsEncodedAndMatchesConfiguredPassword() {
    UserDetails user = userDetailsService.loadUserByUsername("test-user");

    assertNotEquals("test-password", user.getPassword());
    assertTrue(passwordEncoder.matches("test-password", user.getPassword()));
  }

  @Test
  void httpBasicAuthenticatesOnlyWithConfiguredPassword() throws Exception {
    mockMvc
        .perform(get("/actuator/health").with(httpBasic("test-user", "test-password")))
        .andExpect(status().isOk());

    mockMvc
        .perform(get("/actuator/health").with(httpBasic("test-user", "wrong-password")))
        .andExpect(status().isUnauthorized());
  }
}
