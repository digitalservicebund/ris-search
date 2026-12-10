package de.bund.digitalservice.ris.search.controller.api;

import de.bund.digitalservice.ris.search.config.ApiConfig;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Controller to serve the jsonLd context */
@RestController
public class JsonLdContextController {

  private static final String JSONLD_MEDIA_TYPE = "application/ld+json";

  private final Resource contextResource = new ClassPathResource("/jsonld/1_1/v1.jsonld");

  /**
   * Returns the JSON-LD context document. It is served from a static file, but documented as a JSON
   * object instead of a binary string, since that is what clients receive.
   *
   * @return the JSON-LD context
   */
  @GetMapping(path = ApiConfig.Paths.JSONLD_CONTEXT, produces = JSONLD_MEDIA_TYPE)
  @ApiResponse(
      responseCode = "200",
      description = "The JSON-LD context",
      content = @Content(mediaType = JSONLD_MEDIA_TYPE, schema = @Schema(type = "object")))
  public ResponseEntity<Resource> getContext() {
    return ResponseEntity.ok().body(contextResource);
  }
}
