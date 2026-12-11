package de.bund.digitalservice.ris.search.miscellaneous;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.bund.digitalservice.ris.search.config.ContainersIntegrationBase;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/*
 * Test that generates an openapi.json by running the backend and querying the /v3/api-docs
 * endpoint. The file is written to the frontend so it can be used there for type generation.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {
      "swagger.server.url=https://testphase.rechtsinformationen.bund.de",
      "swagger.server.description=Public API (preview)"
    })
@AutoConfigureMockMvc
class SwaggerIntegrationTest extends ContainersIntegrationBase {

  private static final String CHANGELOG_OK_RESPONSES_JSON_PATH =
      "$.paths['/v1/legislation/changelog','/v1/literature/changelog',"
          + "'/v1/literaturnachweise/changelog','/v1/administrative-directive/changelog',"
          + "'/v1/rechtsprechung/changelog'].get.responses['200'].content['*/*'].schema['$ref']";

  @Autowired private MockMvc mockMvc;

  @Test
  void shouldExposeOpenApiEndpoint() throws Exception {
    mockMvc
        .perform(get("/v3/api-docs"))
        .andExpect(status().isOk())
        .andDo(item -> {
          byte[] content = item.getResponse().getContentAsByteArray();
          Path outDir = Paths.get("./../frontend/src/public");

          try {
            Files.createDirectories(outDir);
            File outputFile = new File(outDir.toFile(), "openapi.json");
            // format the file before writing
            ObjectMapper mapper = new ObjectMapper();
            Object jsonObject = mapper.readValue(content, Object.class);
            mapper.writerWithDefaultPrettyPrinter().writeValue(outputFile, jsonObject);
          } catch (IOException exception) {
            throw new RuntimeException(exception);
          }
        })
        .andExpect(
            jsonPath(
                "$.components.schemas.LegislationExpressionSchema.properties['@type'].example",
                Matchers.is("Legislation")))
        .andExpect(
            jsonPath(
                "$.components.schemas.LegislationExpressionSchema.properties['@type'].example",
                Matchers.is("Legislation")))
        .andExpect(
            jsonPath(
                "$.components.schemas.PartialCollectionViewSchema.properties.next.type",
                Matchers.containsInAnyOrder("string", "null")))
        .andExpect(
            jsonPath(
                "$.components.schemas.CaseLawSearchSchema.allOf[1].properties.deviatingDocumentNumber.type",
                Matchers.containsInAnyOrder("array", "null")))
        .andExpect(
            jsonPath(
                "$.components.schemas.ZipDataDownloadSchema.properties.contentUrl.type",
                Matchers.containsInAnyOrder("string", "null")))
        .andExpect(
            jsonPath(
                "$.paths['/v1/context.jsonld'].get.responses['200'].content['application/ld+json'].schema.type",
                Matchers.is("object")))
        .andExpect(
            jsonPath(
                "$.paths['/v1/rechtsprechung/changelog'].get.responses['422']",
                Matchers.notNullValue()))
        .andExpect(jsonPath(CHANGELOG_OK_RESPONSES_JSON_PATH, Matchers.hasSize(5)))
        .andExpect(
            jsonPath(
                CHANGELOG_OK_RESPONSES_JSON_PATH,
                Matchers.everyItem(Matchers.is("#/components/schemas/ChangelogResponse"))))
        .andExpect(
            jsonPath(
                "$.tags[*].name",
                Matchers.containsInAnyOrder(
                    "All documents",
                    "Legislation",
                    "Rechtsprechung",
                    "Statistics",
                    "Document bulk download links")));
  }
}
