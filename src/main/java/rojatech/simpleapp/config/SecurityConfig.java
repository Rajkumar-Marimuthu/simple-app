package rojatech.simpleapp.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.util.matcher.RequestMatcher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    ApiSecurityProblemWriter problemWriter = new ApiSecurityProblemWriter();
    RequestMatcher apiRequests =
        request -> request.getRequestURI().startsWith(request.getContextPath() + "/api/");
    AuthenticationEntryPoint apiAuthenticationEntryPoint =
        (request, response, exception) -> {
          response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Basic realm=\"simpleapp\"");
          problemWriter.write(
              request, response, 401, "Unauthorized", "Authentication is required.");
        };
    AccessDeniedHandler apiAccessDeniedHandler =
        (request, response, exception) ->
            problemWriter.write(request, response, 403, "Forbidden", "The request is forbidden.");

    http.authorizeHttpRequests(authorize -> authorize.anyRequest().authenticated())
        .exceptionHandling(exceptions ->
            exceptions
                .defaultAuthenticationEntryPointFor(apiAuthenticationEntryPoint, apiRequests)
                .defaultAccessDeniedHandlerFor(apiAccessDeniedHandler, apiRequests))
        .httpBasic(Customizer.withDefaults())
        .formLogin(Customizer.withDefaults());

    return http.build();
  }

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public UserDetailsService userDetailsService(
      @Value("${app.security.user.username}") String username,
      @Value("${app.security.user.password}") String password,
      PasswordEncoder passwordEncoder) {
    if (username.isBlank() || password.isBlank()) {
      throw new IllegalStateException(
          "app.security.user.username and app.security.user.password must not be blank");
    }

    UserDetails userDetails =
        User.builder()
            .username(username)
            .password(passwordEncoder.encode(password))
            .roles("USER")
            .build();

    return new InMemoryUserDetailsManager(userDetails);
  }
}
