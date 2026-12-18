package rojatech.simpleapp.documentation;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OpenApiDocumentationController {

  private static final Resource OPENAPI_SPEC =
      new ClassPathResource("openapi/customer-api-v1.yaml");

  @GetMapping(path = "/v3/api-docs.yaml", produces = "application/yaml")
  public ResponseEntity<Resource> getOpenApiSpec() {
    return ResponseEntity.ok()
        .contentType(MediaType.valueOf("application/yaml"))
        .body(OPENAPI_SPEC);
  }
}
