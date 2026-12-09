package de.bund.digitalservice.ris.search.miscellaneous;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import de.bund.digitalservice.ris.search.config.ApiConfig;
import de.bund.digitalservice.ris.search.config.ContainersIntegrationBase;
import de.bund.digitalservice.ris.search.config.TestMockEndpointsController;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import(TestMockEndpointsController.class)
class ErrorResponseIntegrationTest extends ContainersIntegrationBase {

  @Autowired private MockMvc mockMvc;

  @LocalServerPort private int port;

  @Test
  @DisplayName("Should return 403 when using wrong http method")
  void shouldReturn403() throws Exception {

    mockMvc
        .perform(get("/forbidden").contentType(MediaType.TEXT_HTML))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.errors[0].code", Matchers.is("forbidden")))
        .andExpect(
            jsonPath(
                "$.errors[0].message",
                Matchers.is(
                    "Access is not allowed. This includes some cases of improper access such as wrong method.")))
        .andExpect(jsonPath("$.errors[0].parameter", Matchers.is("")));
  }

  @Test
  @DisplayName("Should return 404 when using document number is not found")
  void shouldReturn404() throws Exception {
    mockMvc
        .perform(get("/DOESNOTEXIST").contentType(MediaType.TEXT_HTML))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.errors[0].code", Matchers.is("not_found")))
        .andExpect(
            jsonPath("$.errors[0].message", Matchers.is("The requested data could not be found")))
        .andExpect(jsonPath("$.errors[0].parameter", Matchers.is("")));
  }

  @Test
  @DisplayName("Should return our custom 500 error response on generic exception")
  void shouldReturn500() throws Exception {
    mockMvc
        .perform(get("/internalError").contentType(MediaType.TEXT_HTML))
        .andExpect(status().is5xxServerError())
        .andExpect(jsonPath("$.errors[0].code", Matchers.is("internal_error")))
        .andExpect(
            jsonPath(
                "$.errors[0].message",
                Matchers.is("An unexpected error occurred. Please try again later.")))
        .andExpect(jsonPath("$.errors[0].parameter", Matchers.is("")));
  }

  @Test
  @DisplayName("Should return 400 on argument type mismatch")
  void shouldReturn400MethodArgumentTypeMismatchException() throws Exception {
    mockMvc
        .perform(
            get("/v1/legislation/eli/bund/bgbl-1/2002/s42/regelungstext-1/abschnitt/§-1629")
                .contentType(MediaType.TEXT_HTML))
        .andExpect(status().is(400))
        .andExpect(jsonPath("$.errors[0].code", Matchers.is("bad_request")))
        .andExpect(jsonPath("$.errors[0].message", Matchers.is("The request could not be parsed")))
        .andExpect(jsonPath("$.errors[0].parameter", Matchers.is("")));
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(
      strings = {
        "/clientAbort",
        "/clientAbortDuringJsonFlush",
        "/clientAbortUnwrapped",
        "/asyncRequestNotUsable"
      })
  @DisplayName("Should not return an error when the client closed the connection")
  void shouldGracefullyHandleClientDisconnects(String path) throws Exception {
    mockMvc.perform(get(path).contentType(MediaType.TEXT_HTML)).andExpect(status().isOk());
  }

  @Test
  @DisplayName("Should return 500 when the message is not writable for other reasons")
  void shouldReturn500OnHttpMessageNotWritableExceptionThatIsNotFromClientAbort() throws Exception {
    mockMvc
        .perform(get("/throwHttpMessageNotWritableException").contentType(MediaType.TEXT_HTML))
        .andExpect(status().is5xxServerError())
        .andExpect(jsonPath("$.errors[0].code", Matchers.is("internal_error")));
  }

  @Test
  @DisplayName("Should return 400 on invalid parameter")
  void shouldReturn400OnInvalidParameterException() throws Exception {
    // An actual HttpClient is needed instead of mockMvc to get the tomcat level error
    try (HttpClient client = HttpClient.newHttpClient()) {

      HttpRequest request =
          HttpRequest.newBuilder()
              .uri(URI.create("http://localhost:" + port + "/v1/legislation?searchTerm=f%FCr"))
              .header("Content-Type", "text/html")
              .GET()
              .build();

      HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
      assertThat(response.statusCode()).isEqualTo(400);
    }
  }

  @Test
  void shouldIgnoreMultipartContentTypeWithoutBoundary() {
    String multipartContentTypeWithoutBoundary = "multipart/form-data";

    given()
        .port(port)
        .contentType(multipartContentTypeWithoutBoundary)
        .when()
        .get(ApiConfig.Paths.RECHTSPRECHUNG)
        .then()
        .statusCode(200);
  }

  @Test
  @DisplayName("Should return 200 on 20 token search")
  void shouldReturn200On20TokenSearch() throws Exception {
    String searchTerm =
        IntStream.range(0, 20).mapToObj(i -> "token_" + i).collect(Collectors.joining("+"));

    mockMvc
        .perform(
            get("/v1/rechtsprechung?searchTerm=" + searchTerm).contentType(MediaType.TEXT_HTML))
        .andExpect(status().isOk());
  }

  @Test
  @DisplayName("Should return 400 on exceeded search term limit")
  void shouldReturn400OnExceededSearchTerms() throws Exception {
    String searchTerm =
        IntStream.range(0, 50).mapToObj(i -> "token_" + i).collect(Collectors.joining("+"));

    mockMvc
        .perform(
            get("/v1/rechtsprechung?searchTerm=" + searchTerm).contentType(MediaType.TEXT_HTML))
        .andExpect(status().is4xxClientError())
        .andExpect(jsonPath("$.errors[0].message", Matchers.is("search query limit exceeded")))
        .andExpect(jsonPath("$.errors[0].code", Matchers.is("invalid_parameter")));
  }

  @Test
  @DisplayName("Should return 405 on method not allowed")
  void shouldReturn405OnMethodNotAllowed() throws Exception {
    mockMvc
        .perform(get("/v1/feedback"))
        .andExpect(status().is(405))
        .andExpect(jsonPath("$.errors[0].code", Matchers.is("method_not_allowed")));
  }

  @Test
  @DisplayName("Should return 406 with JSON error body on unacceptable media type")
  void shouldReturnJsonErrorOnUnacceptableMediaType() throws Exception {
    mockMvc
        .perform(get("/v1/rechtsprechung").accept(MediaType.TEXT_XML))
        .andExpect(status().is(406))
        .andExpect(content().contentType(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.errors[0].code", Matchers.is("not_acceptable")));
  }
}
