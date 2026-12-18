package rojatech.simpleapp.acceptance;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import org.springframework.stereotype.Component;

import io.cucumber.spring.ScenarioScope;

@Component
@ScenarioScope
public class CustomerApiScenarioState {

  private URI baseUri;
  private HttpClient httpClient;
  private String authorization;
  private String email;
  private String customerId;
  private String csrfHeaderName;
  private String csrfToken;
  private HttpResponse<String> response;

  public void initialize(int port, String username, String password) {
    baseUri = URI.create("http://127.0.0.1:" + port + "/");
    CookieManager cookieManager = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
    httpClient = HttpClient.newBuilder().cookieHandler(cookieManager).build();
    String credentials = username + ":" + password;
    authorization =
        "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    email = null;
    customerId = null;
    csrfHeaderName = null;
    csrfToken = null;
    response = null;
  }

  public HttpResponse<String> sendGet(String path) throws Exception {
    HttpRequest request =
        HttpRequest.newBuilder(baseUri.resolve(path))
            .header("Authorization", authorization)
            .header("Accept", "application/json")
            .GET()
            .build();
    response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    return response;
  }

  public HttpResponse<String> sendJsonPost(
      String path, String json, String csrfHeader, String token) throws Exception {
    HttpRequest.Builder request =
        HttpRequest.newBuilder(baseUri.resolve(path))
            .header("Authorization", authorization)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json");
    if (csrfHeader != null && token != null) {
      request.header(csrfHeader, token);
    }
    response =
        httpClient.send(
            request.POST(HttpRequest.BodyPublishers.ofString(json)).build(),
            HttpResponse.BodyHandlers.ofString());
    return response;
  }

  public String email() {
    return email;
  }

  public void createUniqueEmail() {
    email = "acceptance-" + UUID.randomUUID() + "@example.test";
  }

  public String customerId() {
    return customerId;
  }

  public void customerId(String customerId) {
    this.customerId = customerId;
  }

  public String csrfHeaderName() {
    return csrfHeaderName;
  }

  public void csrfHeaderName(String csrfHeaderName) {
    this.csrfHeaderName = csrfHeaderName;
  }

  public String csrfToken() {
    return csrfToken;
  }

  public void csrfToken(String csrfToken) {
    this.csrfToken = csrfToken;
  }

  public HttpResponse<String> response() {
    return response;
  }
}
