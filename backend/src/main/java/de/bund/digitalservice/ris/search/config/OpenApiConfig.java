package de.bund.digitalservice.ris.search.config;

import de.bund.digitalservice.ris.search.controller.api.validation.DocumentNumber;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.headers.Header;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.ParameterCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Class to configure OpenAPI */
@Configuration
public class OpenApiConfig {

  @Value("${swagger.server.url}")
  private String url;

  @Value("${swagger.server.description}")
  private String description;

  /**
   * Method to configure OpenAPI
   *
   * @return The OpenAPI object
   */
  @Bean
  public OpenAPI customOpenAPI() {
    Server server = new Server();
    server.setUrl(url);
    server.setDescription(description);

    Contact contact = new Contact();
    contact.setName("DigitalService GmbH des Bundes");
    contact.setUrl("https://digitalservice.bund.de");

    Info info =
        new Info()
            .title("RIS API")
            .version(ApiConfig.VERSION)
            .contact(contact)
            .description(
                "Requests are rate limited per client IP address. Requests exceeding the limit"
                    + " receive a 429 Too Many Requests response. Its Retry-After header contains"
                    + " the number of seconds to wait before sending the next request.");

    return new OpenAPI().info(info).servers(List.of(server));
  }

  /**
   * Documents the format of parameters validated with {@link DocumentNumber}.
   *
   * @return The parameter customizer
   */
  @Bean
  public ParameterCustomizer documentNumberParameterCustomizer() {
    return (parameter, methodParameter) -> {
      if (parameter != null
          && parameter.getSchema() != null
          && methodParameter.hasParameterAnnotation(DocumentNumber.class)) {
        parameter.getSchema().setPattern(DocumentNumber.PATTERN);
      }
      return parameter;
    };
  }

  /**
   * Adds the 429 response of the rate limit filter to every endpoint. The response is defined once
   * in the components, every endpoint references it.
   *
   * @return The OpenAPI customizer
   */
  @Bean
  public OpenApiCustomizer tooManyRequestsResponseCustomizer() {
    ApiResponse tooManyRequests =
        new ApiResponse()
            .description(
                "Too many requests. Wait for the number of seconds given in the Retry-After"
                    + " header before retrying.")
            .addHeaderObject(
                "Retry-After",
                new Header()
                    .description("Number of seconds to wait before sending the next request.")
                    .schema(new IntegerSchema().example(30)))
            .content(
                new Content()
                    .addMediaType(
                        "application/json",
                        new MediaType()
                            .schema(
                                new Schema<>().$ref("#/components/schemas/CustomErrorResponse"))));

    return openApi -> {
      openApi.getComponents().addResponses("TooManyRequests", tooManyRequests);

      ApiResponse reference = new ApiResponse().$ref("#/components/responses/TooManyRequests");
      for (PathItem path : openApi.getPaths().values()) {
        for (Operation operation : path.readOperations()) {
          operation.getResponses().addApiResponse("429", reference);
        }
      }
    };
  }
}
