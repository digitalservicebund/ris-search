package de.bund.digitalservice.ris.utils;

import static com.apicatalog.jsonld.Options.ProcessingPolicy.Fail;

import com.apicatalog.jsonld.Document;
import com.apicatalog.jsonld.JsonLd;
import com.apicatalog.jsonld.Options;
import com.apicatalog.jsonld.loader.DocumentLoader;
import com.apicatalog.web.media.MediaType;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.Collection;
import org.springframework.test.web.servlet.ResultMatcher;

/**
 * Supplies ResutlMatchers to test the structure of api responses according to our jsonld
 * constraints
 */
public class JsonldResultMatchers {

  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

  private static final Document CACHED_CONTEXT_DOC;

  static {
    try (InputStream is = JsonldResultMatchers.class.getResourceAsStream("/jsonld/1_1/v1.jsonld")) {
      if (is == null) {
        throw new IllegalStateException("context.jsonld resource not found");
      }
      CACHED_CONTEXT_DOC = toDocument(OBJECT_MAPPER.readValue(is, Object.class));
    } catch (Exception e) {
      throw new ExceptionInInitializerError("Failed to load JSON-LD context: " + e.getMessage());
    }
  }

  private static final DocumentLoader CACHED_LOADER = (_, _) -> CACHED_CONTEXT_DOC;

  /**
   * Checks if a json response can be fully expanded according to its jsonld context.
   *
   * @return ResultMatcher
   */
  public static ResultMatcher isJsonLdCompliant() {
    return result -> {
      String jsonResponse = result.getResponse().getContentAsString();
      Document document = toDocument(OBJECT_MAPPER.readValue(jsonResponse, Object.class));

      Collection<?> expanded =
          JsonLd.expand(document, Options.with(CACHED_LOADER).undefinedTerms(Fail));

      if (expanded.isEmpty()) {
        throw new AssertionError(
            "Expected JSON-LD response to expand to a non-empty array, but was empty.");
      }
    };
  }

  /** Titanium 2.x consumes plain Java maps/lists, so JSON is parsed with Jackson upfront. */
  private static Document toDocument(Object content) {
    return new Document(null, content, MediaType.JSON_LD, null, null);
  }
}
