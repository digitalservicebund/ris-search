package de.bund.digitalservice.ris.search.controller.api;

import static de.bund.digitalservice.ris.ZipTestUtils.readZipStream;
import static de.bund.digitalservice.ris.utils.JsonldResultMatchers.isJsonLdCompliant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWithIgnoringCase;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.bund.digitalservice.ris.LoadXmlUtils;
import de.bund.digitalservice.ris.search.config.ApiConfig;
import de.bund.digitalservice.ris.search.config.ContainersIntegrationBase;
import de.bund.digitalservice.ris.search.importer.changelog.Changelog;
import de.bund.digitalservice.ris.search.mapper.LiteratureLdmlToOpenSearchMapper;
import de.bund.digitalservice.ris.search.models.opensearch.Literature;
import de.bund.digitalservice.ris.search.repository.objectstorage.LiteratureBucket;
import de.bund.digitalservice.ris.search.service.ChangelogService;
import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.util.MultiValueMap;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class LiteraturnachweiseControllerApiIntegrationTest extends ContainersIntegrationBase {

  @BeforeAll
  public void loadDefaults() {
    loadDefaultData();
  }

  private void addDocumentToBucket() {
    String fileName = documentNumberPresentInBucket + "/" + documentNumberPresentInBucket + ".xml";
    bucket.save(fileName, LoadXmlUtils.loadXmlAsString(Literature.class, fileName));
  }

  @Autowired private MockMvc mockMvc;

  @Autowired private LiteratureBucket bucket;

  private final String documentNumberPresentInBucket = "XXLU000000001";

  @Test
  @DisplayName("Should return literature when using api endpoint with document number")
  void shouldReturnSingleLiteratureJson() throws Exception {

    String documentNumberPersistedInTest = "KALU000000002";
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + "/" + documentNumberPersistedInTest)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpectAll(
            status().isOk(),
            isJsonLdCompliant(),
            jsonPath("$.dokumentnummer", Matchers.is(documentNumberPersistedInTest)),
            jsonPath(
                "$.veroeffentlichungsJahre", Matchers.containsInAnyOrder("1999", "2000", "2001")),
            jsonPath("$.dokumenttypen", Matchers.containsInAnyOrder("Kommentar", "Aufsatz")),
            jsonPath("$.fundstellenUnselbstaendig", Matchers.contains("NJW, 2000, 456-789")),
            jsonPath(
                "$.fundstellenSelbstaendig",
                Matchers.contains("Festschrift für Müller, 2001, 12-34")),
            jsonPath("$.referenzenNorm", Matchers.contains("GG, Art 6 Abs 2 S 1, 1949-05-23")),
            jsonPath("$.haupttitel", Matchers.is("Literatur. Zivilprozessrecht im Wandel")),
            jsonPath("$.dokumentarischerTitel", Matchers.is("Dokumentation ZPO")),
            jsonPath("$.haupttitelzusatz", Matchers.is("Zusatz zu Zivilprozessrecht im Wandel")),
            jsonPath("$.verfasser", Matchers.containsInAnyOrder("Schmidt, Hans", "Becker, Anna")),
            jsonPath("$.mitarbeiter", Matchers.contains("Meier, Karl")),
            jsonPath("$.urheber", Matchers.contains("FOO")),
            jsonPath(
                "$.kongressvermerke",
                Matchers.contains("Internationaler Kongress 2025, Berlin, GER")),
            jsonPath("$.encoding.length()").value(3),
            encoding(
                MediaType.TEXT_HTML_VALUE,
                getDocumentId(documentNumberPersistedInTest, "html"),
                getResourcePath(documentNumberPersistedInTest, "html")),
            encoding(
                MediaType.APPLICATION_XML_VALUE,
                getDocumentId(documentNumberPersistedInTest, "xml"),
                getResourcePath(documentNumberPersistedInTest, "xml")),
            encoding(
                "application/zip",
                ApiConfig.Paths.LITERATURNACHWEISE + "/" + documentNumberPersistedInTest + "/zip",
                getArchivePath(documentNumberPersistedInTest)));
  }

  private static String getResourcePath(String documentNumber, String extension) {
    return ApiConfig.Paths.LITERATURNACHWEISE
        + "/"
        + documentNumber
        + "/"
        + documentNumber
        + "."
        + extension;
  }

  private static String getArchivePath(String documentNumber) {
    return ApiConfig.Paths.LITERATURNACHWEISE + "/" + documentNumber + ".zip";
  }

  private static String getDocumentId(String documentNumber, String format) {
    return ApiConfig.Paths.LITERATURNACHWEISE
        + "/"
        + documentNumber
        + "/"
        + documentNumber
        + "/"
        + format;
  }

  /**
   * Asserts that exactly one encoding with the given format exists and that its {@code @id} and
   * {@code contentUrl} match, so a swapped or duplicated entry is caught.
   */
  private static ResultMatcher encoding(String encodingFormat, String id, String contentUrl) {
    String entry = "$.encoding[?(@.encodingFormat == '" + encodingFormat + "')]";
    return result -> {
      jsonPath(entry + "['@id']").value(contains(id)).match(result);
      jsonPath(entry + ".contentUrl").value(contains(contentUrl)).match(result);
      jsonPath(entry + ".inLanguage").value(contains("de")).match(result);
    };
  }

  @Test
  @DisplayName("Should return not found when using document number is not found")
  void shouldReturnNotFound() throws Exception {

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + "/TEST")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("XML Endpoint Should return error xml when literature not in bucket")
  void shouldReturnNotFoundIfXMLNotPresent() throws Exception {
    mockMvc
        .perform(
            get(getResourcePath("NOT_PRESENT_IN_BUCKET", "xml"))
                .contentType(MediaType.APPLICATION_XML))
        .andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("Should return XML version of a literature item")
  void literatureXMLEndpoint() throws Exception {
    addDocumentToBucket();
    mockMvc
        .perform(
            get(getResourcePath(this.documentNumberPresentInBucket, "xml"))
                .contentType(MediaType.APPLICATION_XML))
        .andExpectAll(
            status().isOk(),
            content()
                .string(
                    startsWithIgnoringCase(
                        "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>")),
            content().contentType("application/xml"));
  }

  @Test
  @DisplayName("Html Endpoint Should return error when literature not in bucket")
  void shouldReturnNotFoundIfHTMLNotPresent() throws Exception {
    mockMvc
        .perform(
            get(getResourcePath("NOT_PRESENT_IN_BUCKET", "html")).contentType(MediaType.TEXT_HTML))
        .andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("Should return HTML version of literature item")
  void shouldReturnSingleLiteratureHtml() throws Exception {
    addDocumentToBucket();
    String responseContent =
        mockMvc
            .perform(
                get(getResourcePath(this.documentNumberPresentInBucket, "html"))
                    .contentType(MediaType.TEXT_HTML))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    assertThat(responseContent)
        .contains(
            "Literatur Test Dokument",
            "I. Äpfel.",
            "1. Dies ist ein literature",
            "Außerdem gib es noch");
  }

  @Test
  @DisplayName("Should return correct item when searching with searchTerm")
  void shouldReturnLiteratureItemWhenUsingSearchTerm() throws Exception {
    final String searchTerm = "Handelsrecht";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + String.format("?searchTerm=%s", searchTerm))
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(isJsonLdCompliant())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0]['item'].documentNumber", Matchers.is("KALU000000001")))
        .andExpect(
            jsonPath(
                "$.member[0]['item'].yearsOfPublication",
                Matchers.containsInAnyOrder("2014", "2024")))
        .andExpect(jsonPath("$.member[0]['item'].documentTypes", Matchers.contains("Auf")))
        .andExpect(
            jsonPath(
                "$.member[0]['item'].dependentReferences", Matchers.contains("BUV, 1982, 123-123")))
        .andExpect(
            jsonPath(
                "$.member[0]['item'].independentReferences",
                Matchers.contains("50 Jahre Betriebs-Berater, 1987, 123-456")))
        .andExpect(
            jsonPath(
                "$.member[0]['item'].headline",
                Matchers.is("Literatur. Einführung in das Handelsrecht")))
        .andExpect(
            jsonPath(
                "$.member[0]['item'].alternativeHeadline",
                Matchers.is("Dokumentation Handelsrecht")))
        .andExpect(jsonPath("$.member[0]['item'].authors", Matchers.contains("Musterfrau, Sabine")))
        .andExpect(
            jsonPath("$.member[0]['item'].collaborators", Matchers.contains("Mustermann, Max")))
        .andExpect(
            jsonPath(
                "$.member[0]['item'].shortReport",
                Matchers.is("Kurzer Bericht über die Entwicklung des Handelsrechts")))
        .andExpect(
            jsonPath(
                "$.member[0]['item'].outline",
                Matchers.nullValue())) // excluded from search results
        .andExpect(jsonPath("$.member[0]['textMatches'][*]['name']", Matchers.hasItem("mainTitle")))
        .andExpect(
            jsonPath(
                "$.member[0]['textMatches'][*]['text']",
                Matchers.hasItem(
                    "Literatur. Einführung in das <mark>%s</mark>".formatted(searchTerm))));
  }

  @Test
  @DisplayName("Search by document number")
  void shouldReturnItemWhenSearchingByDocumentNumber() throws Exception {
    final String documentNumber = "KALU000000002";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + "?documentNumber=" + documentNumber)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is(documentNumber)));
  }

  @Test
  @DisplayName("Search by year of publication")
  void shouldReturnItemWhenSearchingByYearOfPublication() throws Exception {
    final String year = "2020";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + "?yearOfPublication=" + year)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is("KALU000000003")));
  }

  @Test
  @DisplayName("Search by document type")
  void shouldReturnItemWhenSearchingByDocumentType() throws Exception {
    final String documentType = "Buch";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + "?documentType=" + documentType)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is("KALU000000003")));
  }

  @Test
  @DisplayName("Search by author")
  void shouldReturnItemWhenSearchingByAuthor() throws Exception {
    final String author = "Hoffmann, Clara";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + "?author=" + author)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is("KALU000000003")));
  }

  @Test
  @DisplayName("Search by collaborator")
  void shouldReturnItemWhenSearchingByCollaborator() throws Exception {
    final String collaborator = "Mustermann, Max";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + "?collaborator=" + collaborator)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is("KALU000000001")));
  }

  @Test
  @DisplayName("Search by multiple document types")
  void shouldReturnItemsWhenSearchingByMultipleDocumentTypes() throws Exception {
    final String types = "Auf,Buch";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + "?documentType=" + types)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(2)))
        .andExpect(
            jsonPath(
                "$.member[*].item.documentNumber",
                Matchers.containsInAnyOrder("KALU000000001", "KALU000000003")));
  }

  @Test
  @DisplayName("Search by multiple authors")
  void shouldReturnItemsWhenSearchingByMultipleAuthors() throws Exception {
    final String authors = "Hoffmann, Clara,Schmidt, Hans";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + "?author=" + authors)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(2)))
        .andExpect(
            jsonPath(
                "$.member[*].item.documentNumber",
                Matchers.containsInAnyOrder("KALU000000002", "KALU000000003")));
  }

  @Test
  @DisplayName("Search by document type and year of publication")
  void shouldReturnItemWhenSearchingByTypeAndYear() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + "?documentType=Buch&yearOfPublication=2020")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is("KALU000000003")));
  }

  @Test
  @DisplayName("Search by author and collaborator")
  void shouldReturnItemWhenSearchingByAuthorAndCollaborator() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE
                    + "?author=Musterfrau, Sabine&collaborator=Mustermann, Max")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is("KALU000000001")));
  }

  @Test
  @DisplayName("Search by multiple parameters with multiple values")
  void shouldReturnItemsWhenSearchingByMultipleParamsAndValues() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE
                    + "?documentType=Kommentar,Auf&author=Schmidt, Hans,Hoffmann, Clara")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(
            jsonPath(
                "$.member[*].item.documentNumber", Matchers.containsInAnyOrder("KALU000000002")));
  }

  @Test
  @DisplayName("Should return literature items sorted by default")
  void shouldReturnedDefaultSort() throws Exception {
    mockMvc
        .perform(get(ApiConfig.Paths.LITERATURNACHWEISE).contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(3)))
        .andExpect(jsonPath("$.member[0]['item'].documentNumber", Matchers.is("KALU000000003")))
        .andExpect(jsonPath("$.member[1]['item'].documentNumber", Matchers.is("KALU000000001")))
        .andExpect(jsonPath("$.member[2]['item'].documentNumber", Matchers.is("KALU000000002")));
  }

  @Test
  @DisplayName("Should return literature items sorted by date asc")
  void shouldReturnElementsSortedByDateAsc() throws Exception {
    final String sortParam = "date";
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + String.format("?sort=%s", sortParam))
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(3)))
        .andExpect(jsonPath("$.member[0]['item'].documentNumber", Matchers.is("KALU000000002")))
        .andExpect(jsonPath("$.member[1]['item'].documentNumber", Matchers.is("KALU000000001")))
        .andExpect(jsonPath("$.member[2]['item'].documentNumber", Matchers.is("KALU000000003")));
  }

  @Test
  @DisplayName("Should return literature items sorted by date desc")
  void shouldReturnElementsSortedByDateDesc() throws Exception {
    final String sortParam = "-date";
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + String.format("?sort=%s", sortParam))
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(3)))
        .andExpect(jsonPath("$.member[0]['item'].documentNumber", Matchers.is("KALU000000003")))
        .andExpect(jsonPath("$.member[1]['item'].documentNumber", Matchers.is("KALU000000001")))
        .andExpect(jsonPath("$.member[2]['item'].documentNumber", Matchers.is("KALU000000002")));
  }

  @Test
  void itReturnsFileChangesBetweenTimestamps() throws Exception {
    Changelog changelog =
        new Changelog(
            new HashSet<>(List.of("file1/file1.xml")),
            new HashSet<>(List.of("file2/file2.xml")),
            false);
    String changelogContent = new ObjectMapper().writeValueAsString(changelog);

    bucket.save(
        ChangelogService.CHANGELOGS_PREFIX + "2026-07-03T12:00:00.276525407Z", changelogContent);

    String from = "2026-07-03T12:00:00Z";
    String to = "2026-07-04T12:00:00Z";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE_CHANGELOGS)
                .params(MultiValueMap.fromSingleValue(Map.of("from", from, "to", to))))
        .andExpect(status().isOk())
        .andExpect(isJsonLdCompliant())
        .andExpect(jsonPath("$.changed[0].['@id']").value("/v1/literaturnachweise/file1/zip"))
        .andExpect(jsonPath("$.changed[0].['@type']").value("MediaObject"))
        .andExpect(jsonPath("$.deleted[0].['@id']").value("/v1/literaturnachweise/file2"))
        .andExpect(jsonPath("$.deleted[0].['@type']").value("Literaturnachweis"));
  }

  @Test
  @DisplayName("Should return all files belonging to a document in a zip archive")
  void shouldReturnZip() throws Exception {
    addDocumentToBucket();

    String filename = documentNumberPresentInBucket + "/" + documentNumberPresentInBucket + ".xml";

    MvcResult asyncResult =
        mockMvc
            .perform(
                get(ApiConfig.Paths.LITERATURNACHWEISE
                        + "/"
                        + documentNumberPresentInBucket
                        + ".zip")
                    .contentType(MediaType.valueOf("application/zip")))
            .andExpect(request().asyncStarted())
            .andReturn();

    MvcResult result =
        mockMvc
            .perform(asyncDispatch(asyncResult))
            .andExpect(status().isOk())
            .andExpect(content().contentType("application/zip"))
            .andReturn();

    byte[] zipBytes = result.getResponse().getContentAsByteArray();
    ByteArrayInputStream byteInputStream = new ByteArrayInputStream(zipBytes);
    final Map<String, byte[]> files = readZipStream(byteInputStream);

    assertThat(files).hasSize(1).containsKey(filename);

    byte[] fileContent = files.get(filename);
    assertThat(fileContent).isNotEmpty();

    Literature mapped =
        LiteratureLdmlToOpenSearchMapper.mapLdml(new String(fileContent), Instant.now());

    assertThat(mapped).isNotNull();
    assertThat(mapped.documentNumber()).isEqualTo(documentNumberPresentInBucket);
  }

  @Test
  @DisplayName("Should reject zip request with invalid documentNumber")
  void shouldRejectInvalidDocumentNumberInZipRequest() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURNACHWEISE + "/invalid.zip")
                .accept(MediaType.valueOf("application/zip")))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().string(""));
  }

  @Nested
  @TestPropertySource(properties = "html.serve-from-bucket.literature=true")
  class ServeHtmlFromBucket {

    // autowired here, the enclosing instance is bound to the context without the property
    @Autowired private MockMvc mockMvc;

    @Test
    void shouldReturnHtmlFromBucket() throws Exception {
      String storedHtml = "<html><body><p>Vorgerendert: äöüß §</p></body></html>";
      bucket.save(
          documentNumberPresentInBucket + "/" + documentNumberPresentInBucket + ".html",
          storedHtml);

      mockMvc
          .perform(
              get(getResourcePath(documentNumberPresentInBucket, "html"))
                  .contentType(MediaType.TEXT_HTML))
          .andExpectAll(
              status().isOk(),
              content().contentType("text/html;charset=UTF-8"),
              content().string(storedHtml));
    }

    @Test
    void shouldReturn404WhenHtmlIsMissing() throws Exception {
      // the bucket is not cleared between tests, so use a document that never gets html
      mockMvc
          .perform(
              get(getResourcePath("NOT_PRESENT_IN_BUCKET", "html"))
                  .contentType(MediaType.TEXT_HTML))
          .andExpect(status().isNotFound());
    }
  }
}
