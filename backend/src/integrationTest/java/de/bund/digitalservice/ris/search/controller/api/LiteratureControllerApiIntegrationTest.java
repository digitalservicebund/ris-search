package de.bund.digitalservice.ris.search.controller.api;

import static de.bund.digitalservice.ris.ZipTestUtils.readZipStream;
import static de.bund.digitalservice.ris.utils.JsonldResultMatchers.isJsonLdCompliant;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.util.MultiValueMap;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class LiteratureControllerApiIntegrationTest extends ContainersIntegrationBase {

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
  void shouldReturnSingleLiteratureJson() throws Exception {

    String documentNumberPersistedInTest = "KALU000000002";
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + "/" + documentNumberPersistedInTest)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpectAll(
            status().isOk(),
            isJsonLdCompliant(),
            jsonPath("$.documentNumber", Matchers.is(documentNumberPersistedInTest)),
            jsonPath("$.yearsOfPublication", Matchers.containsInAnyOrder("1999", "2000", "2001")),
            jsonPath("$.documentTypes", Matchers.containsInAnyOrder("Kommentar", "Aufsatz")),
            jsonPath("$.dependentReferences", Matchers.contains("NJW, 2000, 456-789")),
            jsonPath(
                "$.independentReferences",
                Matchers.contains("Festschrift für Müller, 2001, 12-34")),
            jsonPath("$.normReferences", Matchers.contains("GG, Art 6 Abs 2 S 1, 1949-05-23")),
            jsonPath("$.headline", Matchers.is("Literatur. Zivilprozessrecht im Wandel")),
            jsonPath("$.alternativeHeadline", Matchers.is("Dokumentation ZPO")),
            jsonPath("$.headlineAdditions", Matchers.is("Zusatz zu Zivilprozessrecht im Wandel")),
            jsonPath("$.authors", Matchers.containsInAnyOrder("Schmidt, Hans", "Becker, Anna")),
            jsonPath("$.collaborators", Matchers.contains("Meier, Karl")),
            jsonPath("$.originators", Matchers.contains("FOO")),
            jsonPath(
                "$.conferenceNotes",
                Matchers.contains("Internationaler Kongress 2025, Berlin, GER")),
            jsonPath("$.languages", Matchers.contains("deu", "eng")),
            jsonPath(
                "$.shortReport",
                Matchers.is("Ein Überblick über die Entwicklung der Rechtsprechung")),
            jsonPath(
                "$.outline", Matchers.is("Teil A: Einführung; Teil B: Praxisfälle; Teil C: Fazit")),
            jsonPath(
                "$.encoding[*]['@id']",
                containsInAnyOrder(
                    "/v1/literature/" + documentNumberPersistedInTest + "/html",
                    "/v1/literature/" + documentNumberPersistedInTest + "/xml",
                    "/v1/literature/" + documentNumberPersistedInTest + "/zip")),
            jsonPath(
                "$.encoding[*].contentUrl",
                containsInAnyOrder(
                    "/v1/literature/" + documentNumberPersistedInTest + ".html",
                    "/v1/literature/" + documentNumberPersistedInTest + ".xml",
                    "/v1/literature/" + documentNumberPersistedInTest + ".zip")));
  }

  @Test
  void shouldReturnNotFound() throws Exception {

    mockMvc
        .perform(get(ApiConfig.Paths.LITERATURE + "/TEST").contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isNotFound());
  }

  @Test
  void shouldReturnNotFoundIfXMLNotPresent() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + "/NOT_PRESENT_IN_BUCKET.xml")
                .contentType(MediaType.APPLICATION_XML))
        .andExpect(status().isNotFound());
  }

  @Test
  void literatureXMLEndpoint() throws Exception {
    addDocumentToBucket();
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + "/" + this.documentNumberPresentInBucket + ".xml")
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
  void shouldReturnNotFoundIfHTMLNotPresent() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + "/NOT_PRESENT_IN_BUCKET.html")
                .contentType(MediaType.TEXT_HTML))
        .andExpect(status().isNotFound());
  }

  @Test
  void shouldReturnSingleLiteratureHtml() throws Exception {
    addDocumentToBucket();
    String responseContent =
        mockMvc
            .perform(
                get(ApiConfig.Paths.LITERATURE + "/" + this.documentNumberPresentInBucket + ".html")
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
  void shouldReturnLiteratureItemWhenUsingSearchTerm() throws Exception {
    final String searchTerm = "Handelsrecht";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + String.format("?searchTerm=%s", searchTerm))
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
  void shouldReturnItemWhenSearchingByDocumentNumber() throws Exception {
    final String documentNumber = "KALU000000002";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + "?documentNumber=" + documentNumber)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is(documentNumber)));
  }

  @Test
  void shouldReturnItemWhenSearchingByYearOfPublication() throws Exception {
    final String year = "2020";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + "?yearOfPublication=" + year)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is("KALU000000003")));
  }

  @Test
  void shouldReturnItemWhenSearchingByDocumentType() throws Exception {
    final String documentType = "Buch";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + "?documentType=" + documentType)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is("KALU000000003")));
  }

  @Test
  void shouldReturnItemWhenSearchingByAuthor() throws Exception {
    final String author = "Hoffmann, Clara";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + "?author=" + author)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is("KALU000000003")));
  }

  @Test
  void shouldReturnItemWhenSearchingByCollaborator() throws Exception {
    final String collaborator = "Mustermann, Max";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + "?collaborator=" + collaborator)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is("KALU000000001")));
  }

  @Test
  void shouldReturnItemsWhenSearchingByMultipleDocumentTypes() throws Exception {
    final String types = "Auf,Buch";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + "?documentType=" + types)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(2)))
        .andExpect(
            jsonPath(
                "$.member[*].item.documentNumber",
                Matchers.containsInAnyOrder("KALU000000001", "KALU000000003")));
  }

  @Test
  void shouldReturnItemsWhenSearchingByMultipleAuthors() throws Exception {
    final String authors = "Hoffmann, Clara,Schmidt, Hans";

    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + "?author=" + authors)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(2)))
        .andExpect(
            jsonPath(
                "$.member[*].item.documentNumber",
                Matchers.containsInAnyOrder("KALU000000002", "KALU000000003")));
  }

  @Test
  void shouldReturnItemWhenSearchingByTypeAndYear() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + "?documentType=Buch&yearOfPublication=2020")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is("KALU000000003")));
  }

  @Test
  void shouldReturnItemWhenSearchingByAuthorAndCollaborator() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE
                    + "?author=Musterfrau, Sabine&collaborator=Mustermann, Max")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(jsonPath("$.member[0].item.documentNumber", Matchers.is("KALU000000001")));
  }

  @Test
  void shouldReturnItemsWhenSearchingByMultipleParamsAndValues() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE
                    + "?documentType=Kommentar,Auf&author=Schmidt, Hans,Hoffmann, Clara")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(1)))
        .andExpect(
            jsonPath(
                "$.member[*].item.documentNumber", Matchers.containsInAnyOrder("KALU000000002")));
  }

  @Test
  void shouldReturnedDefaultSort() throws Exception {
    mockMvc
        .perform(get(ApiConfig.Paths.LITERATURE).contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(3)))
        .andExpect(jsonPath("$.member[0]['item'].documentNumber", Matchers.is("KALU000000003")))
        .andExpect(jsonPath("$.member[1]['item'].documentNumber", Matchers.is("KALU000000001")))
        .andExpect(jsonPath("$.member[2]['item'].documentNumber", Matchers.is("KALU000000002")));
  }

  @Test
  void shouldReturnElementsSortedByDateAsc() throws Exception {
    final String sortParam = "date";
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + String.format("?sort=%s", sortParam))
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.member", hasSize(3)))
        .andExpect(jsonPath("$.member[0]['item'].documentNumber", Matchers.is("KALU000000002")))
        .andExpect(jsonPath("$.member[1]['item'].documentNumber", Matchers.is("KALU000000001")))
        .andExpect(jsonPath("$.member[2]['item'].documentNumber", Matchers.is("KALU000000003")));
  }

  @Test
  void shouldReturnElementsSortedByDateDesc() throws Exception {
    final String sortParam = "-date";
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + String.format("?sort=%s", sortParam))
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
            get(ApiConfig.Paths.LITERATURE_CHANGELOGS)
                .params(MultiValueMap.fromSingleValue(Map.of("from", from, "to", to))))
        .andExpect(status().isOk())
        .andExpect(isJsonLdCompliant())
        .andExpect(jsonPath("$.changed[0].['@id']").value("/v1/literaturnachweise/file1/zip"))
        .andExpect(jsonPath("$.changed[0].['@type']").value("MediaObject"))
        .andExpect(jsonPath("$.deleted[0].['@id']").value("/v1/literaturnachweise/file2"))
        .andExpect(jsonPath("$.deleted[0].['@type']").value("Literaturnachweis"));
  }

  @Test
  void shouldReturnZip() throws Exception {
    addDocumentToBucket();

    String filename = documentNumberPresentInBucket + "/" + documentNumberPresentInBucket + ".xml";

    MvcResult asyncResult =
        mockMvc
            .perform(
                get(ApiConfig.Paths.LITERATURE + "/" + documentNumberPresentInBucket + ".zip")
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
  void shouldRejectInvalidDocumentNumberInZipRequest() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.LITERATURE + "/invalid.zip")
                .accept(MediaType.valueOf("application/zip")))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().string(""));
  }
}
