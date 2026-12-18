package rojatech.simpleapp.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertThrows;

class SecurityConfigTests {

  private final SecurityConfig securityConfig = new SecurityConfig();
  private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

  @Test
  void rejectsBlankConfiguredUsername() {
    assertThrows(
        IllegalStateException.class,
        () -> securityConfig.userDetailsService(" ", "test-password", passwordEncoder));
  }

  @Test
  void rejectsBlankConfiguredPassword() {
    assertThrows(
        IllegalStateException.class,
        () -> securityConfig.userDetailsService("test-user", " ", passwordEncoder));
  }
}
