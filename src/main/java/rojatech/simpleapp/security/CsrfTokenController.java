package rojatech.simpleapp.security;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import rojatech.simpleapp.api.generated.model.CsrfTokenResponse;

@RestController
public class CsrfTokenController {

  @GetMapping(path = "/csrf", produces = "application/json")
  public ResponseEntity<CsrfTokenResponse> getCsrfToken(HttpServletRequest request) {
    Object csrfTokenAttribute = request.getAttribute(CsrfToken.class.getName());
    if (!(csrfTokenAttribute instanceof CsrfToken csrfToken)) {
      throw new IllegalStateException("CSRF token is unavailable for this request");
    }

    CsrfTokenResponse response =
        new CsrfTokenResponse()
            .headerName(csrfToken.getHeaderName())
            .parameterName(csrfToken.getParameterName())
            .token(csrfToken.getToken());
    return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(response);
  }
}
