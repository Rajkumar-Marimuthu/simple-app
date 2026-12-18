package rojatech.simpleapp.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.jayway.jsonpath.JsonPath;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiSecurityProblemWriterTests {

  @Test
  void escapesJsonSpecialCharactersInProblemFields() throws Exception {
    String requestUri = "/api/\"\\\b\f\n\r\t\u0001";
    String title = "Unauthorized \"\\";
    String detail = "detail\b\f\n\r\t\u0001";
    MockHttpServletRequest request = new MockHttpServletRequest("GET", requestUri);
    MockHttpServletResponse response = new MockHttpServletResponse();

    new ApiSecurityProblemWriter().write(request, response, 401, title, detail);

    String body = response.getContentAsString();
    assertEquals(401, response.getStatus());
    assertTrue(
        MediaType.APPLICATION_PROBLEM_JSON.isCompatibleWith(
            MediaType.parseMediaType(response.getContentType())));
    assertEquals(title, JsonPath.read(body, "$.title"));
    assertEquals(detail, JsonPath.read(body, "$.detail"));
    assertEquals(requestUri, JsonPath.read(body, "$.instance"));
  }
}
