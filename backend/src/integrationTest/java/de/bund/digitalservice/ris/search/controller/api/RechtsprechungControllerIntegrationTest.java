package de.bund.digitalservice.ris.search.controller.api;

import static de.bund.digitalservice.ris.ZipTestUtils.readZipStream;
import static de.bund.digitalservice.ris.utils.JsonldResultMatchers.isJsonLdCompliant;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWithIgnoringCase;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import de.bund.digitalservice.ris.SharedTestConstants;
import de.bund.digitalservice.ris.search.config.ApiConfig;
import de.bund.digitalservice.ris.search.config.ContainersIntegrationBase;
import de.bund.digitalservice.ris.search.importer.changelog.Changelog;
import de.bund.digitalservice.ris.search.models.PublicationStatus;
import de.bund.digitalservice.ris.search.models.opensearch.CaseLawDocumentationUnit;
import de.bund.digitalservice.ris.search.repository.objectstorage.CaseLawBucket;
import de.bund.digitalservice.ris.search.service.ChangelogService;
import de.bund.digitalservice.ris.search.service.IndexCaselawService;
import de.bund.digitalservice.ris.search.utils.CaseLawLdmlTemplateUtils;
import de.bund.digitalservice.ris.utils.CaseLawXmlValidator;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.Month;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.hamcrest.Matchers;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.util.MultiValueMap;

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "html.serve-from-bucket.case-law=false")
@AutoConfigureMockMvc
class RechtsprechungControllerIntegrationTest extends ContainersIntegrationBase {

  @Autowired private IndexCaselawService indexCaselawService;
  @Autowired private MockMvc mockMvc;
  @Autowired private CaseLawBucket bucket;
  private final CaseLawLdmlTemplateUtils caseLawLdmlTemplateUtils = new CaseLawLdmlTemplateUtils();
  private final String documentNumber = "BFRE000107055";

  private String createTestCaseLawLdml() throws IOException {
    LocalDate decisionDate = LocalDate.of(2023, Month.JANUARY, 2);

    Map<String, Object> context = new HashMap<>();
    context.put("documentNumber", this.documentNumber);
    context.put("courtType", "FG");
    context.put("location", "Berlin");
    context.put("documentType", "Urteil");
    context.put("decisionDate", decisionDate.toString());
    context.put("leitsatz", "Das ist der Leitsatz");
    context.put("otherLongText", "Sonstiger Langtext");
    context.put("otherHeadnote", "Sonstiger Orientierungssatz");
    context.put("publicationStatus", PublicationStatus.UNPUBLISHED.toString());
    context.put(
        "background",
        """
                    <akn:hcontainer ris:domainTerm="Randnummer" eId="randnummer-1" name="Randnummer">
                        <akn:num>1</akn:num>
                        <akn:content>
                            <akn:p>Example Tatbestand/CaseFacts. More background</akn:p>
                        </akn:content>
                    </akn:hcontainer>
                    <akn:p style="text-align:center">
                        <akn:img src="Attachment.png" alt="Abbildung"/>
                    </akn:p>
        """);

    return caseLawLdmlTemplateUtils.getXmlFromTemplateWithValidation(
        context, CaseLawXmlValidator.Type.DECISION);
  }

  private String getResourcePath(String fileName, String extension) {
    return ApiConfig.Paths.RECHTSPRECHUNG + "/" + fileName + "." + extension;
  }

  private String getResourcePath(String extension) {
    return getResourcePath(this.documentNumber, extension);
  }

  @BeforeEach
  void setUpSearchControllerApiTest() throws IOException {
    clearBuckets();
    clearRepositoryData();
    String testCaseLawLdml = createTestCaseLawLdml();
    caseLawBucket.save(this.documentNumber + "/" + this.documentNumber + ".xml", testCaseLawLdml);
    caseLawBucket.save(this.documentNumber + "/Attachment.png", "picture");
  }

  @Test
  @DisplayName("Should return rechtsprechung when using api endpoint with document number")
  void shouldReturnSingleCaselawJson() throws Exception {
    indexCaselawService.reindexAll(SharedTestConstants.TIMESTAMP_2024_01_01_AS_STRING);

    mockMvc
        .perform(
            get(ApiConfig.Paths.RECHTSPRECHUNG + "/" + this.documentNumber)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(isJsonLdCompliant())
        .andExpectAll(
            status().isOk(),
            jsonPath("$.aktenzeichen", Matchers.is("fileNumber test")),
            jsonPath("$.dokumentNummer", Matchers.is(this.documentNumber)),
            jsonPath("$.kurztitel", Matchers.is("the title")),
            jsonPath("$.celex", Matchers.is("testCelex")),
            jsonPath("$.gericht", Matchers.is("Test court label")),
            jsonPath("$.gerichtsbarkeit", Matchers.is("Test jurisdiction type")),
            jsonPath("$.dokumenttyp", Matchers.is("Urteil")),
            jsonPath("$.datum", Matchers.is("2023-01-02")),
            jsonPath("$.datumsTyp", Matchers.is("Entscheidungsdatum")),
            jsonPath("$.leitsatz", Matchers.is("Das ist der Leitsatz")),
            jsonPath("$.sonstigerLangtext", Matchers.is("Sonstiger Langtext")),
            jsonPath("$.rechtskraft", Matchers.is("Ja")),
            jsonPath("$.sonstigerOrientierungssatz", Matchers.is("Sonstiger Orientierungssatz")),
            jsonPath("$.tatbestand", Matchers.is("Example Tatbestand/CaseFacts. More background")),
            jsonPath("$.publicationStatus").doesNotExist(),
            jsonPath("$.error").doesNotExist(),
            jsonPath("$.documentationOffice").doesNotExist(),
            jsonPath("$.abweichendeAktenzeichen[0]").value("1 BvR 839, 899/96"),
            jsonPath("$.abweichendeDaten[0]").value("2020-03-03"),
            jsonPath("$.abweichendeDaten[1]").value("2022-02-04"),
            jsonPath("$.abweichendeDokumentnummern[0]").value("ABC"),
            jsonPath("$.abweichendeDokumentnummern[1]").value("DEF"),
            jsonPath("$.abweichendeEclis[0]").value("ECLI 1"),
            jsonPath("$.abweichendeEclis[1]").value("ECLI 2"),
            jsonPath("$.berufsbilder[0]").value("jobProfile test 1"),
            jsonPath("$.berufsbilder[1]").value("jobProfile test 2"),
            jsonPath("$.kuendigungsarten[0]").value("dismissalType test"),
            jsonPath("$.herkunftslaender[0]").value("Frankreich"),
            jsonPath("$.herkunftslaender[1]").value("Deutschland"),
            jsonPath("$.regionen[0]").value("NW"),
            jsonPath("$.tarifvertraege[0]").value("Stehende Bühnen"),
            jsonPath("$.kuendigungsgruende[0]").value("Straftat"),
            jsonPath("$.mitwirkendeRichter[0]").value("Meier"),
            jsonPath("$.mitwirkendeRichter[1]").value("Müller"),
            jsonPath("$.vorgehendeEntscheidungen[*].dokumentnummer")
                .value(
                    contains(
                        "previous decision document number 1",
                        "previous decision document number 2")),
            jsonPath("$.nachgehendeEntscheidungen[*].dokumentnummer")
                .value(
                    contains(
                        "ensuing decision document number 1",
                        "ensuing decision document number 2")),
            jsonPath(
                    "$.zitierungenLiteraturUnselbststaendig[?(@.richtung == 'aktiv')].dokumentnummer")
                .value(contains("STLU991393280")),
            jsonPath(
                    "$.zitierungenLiteraturUnselbststaendig[?(@.richtung == 'passiv')].dokumentnummer")
                .value(contains("SBLU000539216")),
            jsonPath(
                    "$.zitierungenLiteraturSelbststaendig[?(@.richtung == 'aktiv')].dokumentnummer")
                .value(contains("KSLS071671727")),
            jsonPath(
                    "$.zitierungenLiteraturSelbststaendig[?(@.richtung == 'passiv')].dokumentnummer")
                .value(contains("KSLS071671728")),
            jsonPath("$.zitierungenRechtsprechung[?(@.richtung == 'aktiv')].dokumentnummer")
                .value(contains("BVRE100338409")),
            jsonPath("$.zitierungenRechtsprechung[?(@.richtung == 'passiv')].dokumentnummer")
                .value(contains("JURE100074208")),
            jsonPath(
                    "$.zitierungenVerwaltungsvorschriften[?(@.richtung == 'aktiv')].dokumentnummer")
                .value(contains("KSNR008561615")),
            jsonPath(
                    "$.zitierungenVerwaltungsvorschriften[?(@.richtung == 'passiv')].dokumentnummer")
                .value(contains("KSNR006800006")),
            jsonPath("$.amtlicheFundstellen[0]").value("BGHSt 67, 273-284"),
            jsonPath("$.nichtamtlicheFundstellen[0]").value("DStR 2023, 1430-1435"),
            jsonPath("$.gesetzeskraft[0]").value("vereinbar mit höherrangigem Recht, Bremen"),
            jsonPath("$.normenkette[0]")
                .value("normReference test singleNorm test 05.02.2021 2020"),
            jsonPath("$.normenkette[1]")
                .value("normReference test singleNorm 2 test 06.03.2022 2022"),
            jsonPath("$.normenkette[2]")
                .value("normReference without SingleNorms officialLongTitle"),
            jsonPath("$.sachgebiete[0]").value("fieldOfLaw test"),
            jsonPath("$.streitjahre[0]").value("2024"),
            jsonPath("$.fehlerhafteGerichte[0]").value("deviating court 1"),
            jsonPath("$.fehlerhafteGerichte[1]").value("deviating court 2"),
            jsonPath("$.datenDerMuendlichenVerhandlung[0]").value("2021-02-03"),
            jsonPath("$.definitionen[0]").value("indirekte Steuern"),
            jsonPath("$.definitionen[1]").value("Sachgesamtheit"),
            jsonPath("$.gesetzgebungsauftrag").value("Ja"),
            jsonPath("$.langtextdatum").value("2016-06-15"),
            jsonPath("$.revision").value("Ja"),
            jsonPath("$.letzteVeroeffentlichung").value("2026-03-20"),
            jsonPath("$.erstveroeffentlichung").value("2026-03-18"),
            jsonPath("$.abweichendeMeinung")
                .value(
                    "dissenting test, Dr. Phil. Max Mustermann: referenced opinions test 1, Maxima Mustermann: referenced opinions test 2"),
            jsonPath(
                "$.encoding[*]['@id']",
                containsInAnyOrder(
                    "/v1/rechtsprechung/" + this.documentNumber + "/html",
                    "/v1/rechtsprechung/" + this.documentNumber + "/xml",
                    "/v1/rechtsprechung/" + this.documentNumber + "/pdf",
                    "/v1/rechtsprechung/" + this.documentNumber + "/zip")),
            jsonPath(
                "$.encoding[*].contentUrl",
                containsInAnyOrder(
                    "/v1/rechtsprechung/" + this.documentNumber + ".html",
                    "/v1/rechtsprechung/" + this.documentNumber + ".xml",
                    "/v1/rechtsprechung/" + this.documentNumber + ".pdf",
                    "/v1/rechtsprechung/" + this.documentNumber + ".zip")));
  }

  @Test
  @DisplayName("Should return Zitierungen as objects with all their fields")
  void shouldReturnZitierungenAsObjects() throws Exception {
    indexCaselawService.reindexAll(SharedTestConstants.TIMESTAMP_2024_01_01_AS_STRING);

    mockMvc
        .perform(
            get(ApiConfig.Paths.RECHTSPRECHUNG + "/" + this.documentNumber)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(isJsonLdCompliant())
        .andExpectAll(
            status().isOk(),
            jsonPath("$.zitierungenRechtsprechung[0].referenzUri")
                .value("ris:/rechtsprechung/BVRE100338409"),
            jsonPath("$.zitierungenRechtsprechung[0].artDerZitierung").value("Vergleiche"),
            jsonPath("$.zitierungenRechtsprechung[0].gericht.gerichtstyp").value("VerfGH"),
            jsonPath("$.zitierungenRechtsprechung[0].gericht.gerichtsort").value("München"),
            jsonPath("$.zitierungenRechtsprechung[0].gericht.gerichtsbarkeit")
                .value("Verfassungsgerichtsbarkeit"),
            jsonPath("$.zitierungenRechtsprechung[0].entscheidungsdatum").value("1983-12-02"),
            jsonPath("$.zitierungenRechtsprechung[0].aktenzeichen").value("Vf. 94-VI-81"),
            jsonPath("$.zitierungenLiteraturUnselbststaendig[1].autor").value("Knopp, Lothar"),
            jsonPath("$.zitierungenLiteraturUnselbststaendig[1].dokumenttyp").value("Aufsatz"),
            jsonPath("$.zitierungenLiteraturUnselbststaendig[1].fundstelle.periodikum.abkuerzung")
                .value("NVwZ"),
            jsonPath("$.zitierungenLiteraturUnselbststaendig[1].fundstelle.periodikum.titel")
                .value("Neue Zeitschrift für Verwaltungsrecht"),
            jsonPath("$.zitierungenLiteraturUnselbststaendig[1].fundstelle.zitatstelle")
                .value("2016, 1139-1141"),
            jsonPath("$.zitierungenLiteraturSelbststaendig[0].autor").value("Arnauld, Andreas von"),
            jsonPath("$.zitierungenLiteraturSelbststaendig[0].titel")
                .value("Die Freiheitsrechte und ihre Schranken"),
            jsonPath("$.zitierungenLiteraturSelbststaendig[0].veroeffentlichungsjahr")
                .value("1999"),
            jsonPath("$.zitierungenVerwaltungsvorschriften[1].artDerZitierung").value("Anwendung"),
            jsonPath("$.zitierungenVerwaltungsvorschriften[1].jurisAbkuerzung")
                .value("VR BA 1986-01-16 16/86"),
            jsonPath("$.zitierungenVerwaltungsvorschriften[1].fundstelle.periodikum.abkuerzung")
                .value("Dienstbl BA RdErl"));
  }

  @Test
  @DisplayName("Should return vorgehende and nachgehende Entscheidungen as objects")
  void shouldReturnVerknuepfteEntscheidungenAsObjects() throws Exception {
    indexCaselawService.reindexAll(SharedTestConstants.TIMESTAMP_2024_01_01_AS_STRING);

    mockMvc
        .perform(
            get(ApiConfig.Paths.RECHTSPRECHUNG + "/" + this.documentNumber)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(isJsonLdCompliant())
        .andExpectAll(
            status().isOk(),
            jsonPath("$.vorgehendeEntscheidungen[0].referenzUri")
                .value("ris:/rechtsprechung/KORE300002025"),
            jsonPath("$.vorgehendeEntscheidungen[0].dokumenttyp")
                .value("previous decision document type"),
            jsonPath("$.vorgehendeEntscheidungen[0].entscheidungsdatum").value("2020-01-01"),
            jsonPath("$.vorgehendeEntscheidungen[0].aktenzeichen")
                .value("previous decision file number"),
            jsonPath("$.vorgehendeEntscheidungen[0].gericht.gerichtstyp")
                .value("previous decision court type"),
            jsonPath("$.vorgehendeEntscheidungen[0].gericht.gerichtsort")
                .value("previous decision court location"),
            jsonPath("$.nachgehendeEntscheidungen[0].art").value("anhängig"),
            jsonPath("$.nachgehendeEntscheidungen[0].referenzUri")
                .value("ris:/rechtsprechung/JURE100074208"),
            jsonPath("$.nachgehendeEntscheidungen[0].dokumenttyp")
                .value("ensuing decision document type"),
            jsonPath("$.nachgehendeEntscheidungen[0].entscheidungsdatum").value("2022-10-01"),
            jsonPath("$.nachgehendeEntscheidungen[0].mitteilungsdatum").value("2022-11-15"),
            jsonPath("$.nachgehendeEntscheidungen[0].aktenzeichen")
                .value("ensuing decision file number"),
            jsonPath("$.nachgehendeEntscheidungen[0].gericht.gerichtstyp")
                .value("ensuing decision court type"),
            jsonPath("$.nachgehendeEntscheidungen[1].vermerk").value("ensuing decision note"));
  }

  @Test
  @DisplayName("Should return pending proceeding specific fields when using api endpoint")
  void shouldReturnPendingProceedingFieldsInJson() throws Exception {
    String pendingProceedingDocumentNumber = "BFRE000107056";
    Map<String, Object> context = new HashMap<>();
    context.put("documentNumber", pendingProceedingDocumentNumber);
    context.put("pendingProceeding", true);
    String pendingProceedingXml =
        caseLawLdmlTemplateUtils.getXmlFromTemplateWithValidation(
            context, CaseLawXmlValidator.Type.PENDING_PROCEEDING);
    caseLawBucket.save(
        pendingProceedingDocumentNumber + "/" + pendingProceedingDocumentNumber + ".xml",
        pendingProceedingXml);

    indexCaselawService.reindexAll(SharedTestConstants.TIMESTAMP_2024_01_01_AS_STRING);

    mockMvc
        .perform(
            get(ApiConfig.Paths.RECHTSPRECHUNG + "/" + pendingProceedingDocumentNumber)
                .contentType(MediaType.APPLICATION_JSON))
        .andExpectAll(
            status().isOk(),
            jsonPath("$.erledigung").value("Ja"),
            jsonPath("$.erledigungsvermerk").value("Erledigungsvermerk"),
            jsonPath("$.rechtsfrageGesamt", Matchers.is("Rechtsfrage (gesamt)")),
            jsonPath("$.rechtsfrage", Matchers.is("Rechtsfrage")),
            jsonPath("$.rechtsmittelfuehrer").value("Rechtsmittelführer"),
            jsonPath("$.rechtsmittelzulassung").value("Rechtsmittelzulassung"),
            jsonPath("$.mitteilungsdatum").value("2020-01-01"),
            jsonPath("$.datumsTyp").value("Mitteilungsdatum"));
  }

  @Test
  @DisplayName("Should set vorabdokument to true if vorabdokument")
  void responseContainsVorabdokumentValue() throws Exception {
    CaseLawDocumentationUnit docUnit =
        CaseLawDocumentationUnit.builder()
            .documentNumber("FOOB000000001")
            .vorabdokument(true)
            .build();

    this.caseLawRepository.save(docUnit);

    mockMvc
        .perform(
            get(ApiConfig.Paths.RECHTSPRECHUNG + "/FOOB000000001")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isOk())
        .andExpect(isJsonLdCompliant())
        .andExpect(jsonPath("$.vorabdokument", equalTo(true)));
  }

  @Test
  @DisplayName("Should return not found when using document number is not found")
  void shouldReturnNotFound() throws Exception {

    mockMvc
        .perform(
            get(ApiConfig.Paths.RECHTSPRECHUNG + "/TEST").contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("Should return XML version of a decision")
  void textLegislationXMLEndpoint() throws Exception {
    mockMvc
        .perform(get(getResourcePath("xml")).contentType(MediaType.APPLICATION_XML))
        .andExpectAll(
            status().isOk(),
            content().string(startsWithIgnoringCase("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")),
            content().contentType("application/xml"));
  }

  @Test
  @DisplayName("Should return rechtsprechung as html when using api endpoint with document number")
  void shouldReturnSingleRechtsprechungHtml() throws Exception {

    String responseContent =
        mockMvc
            .perform(get(getResourcePath("html")).contentType(MediaType.TEXT_HTML))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    assertThat(responseContent)
        .contains("Das ist der Leitsatz", "Sonstiger Orientierungssatz", "Tatbestand");
  }

  @Test
  @DisplayName("Should return rechtsprechung and attachment in zip when using api endpoint for zip")
  void shouldReturnRechtsprechungZip() throws Exception {

    MvcResult asyncResult =
        mockMvc
            .perform(get(getResourcePath("zip")).contentType("application/zip"))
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

    assertThat(files)
        .containsOnly(
            Map.entry(
                this.documentNumber + "/" + this.documentNumber + ".xml",
                createTestCaseLawLdml().getBytes()),
            Map.entry(this.documentNumber + "/Attachment.png", "picture".getBytes()));
  }

  @Test
  @DisplayName("Should reject zip request with invalid documentNumber")
  void shouldRejectInvalidDocumentNumberInZipRequest() throws Exception {
    mockMvc
        .perform(
            get(getResourcePath("invalid", "zip")).accept(MediaType.valueOf("application/zip")))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().string(""));
  }

  @ParameterizedTest
  @ValueSource(strings = {"zip", "pdf"})
  @DisplayName("Should explain invalid documentNumber in JSON when no Accept header is sent")
  void shouldReturnJsonErrorForInvalidDocumentNumberWithoutAcceptHeader(String extension)
      throws Exception {
    mockMvc
        .perform(get(getResourcePath("invalid", extension)))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.errors[0].code").value("invalid_parameter_value"))
        .andExpect(jsonPath("$.errors[0].message").value("Invalid document number format"))
        .andExpect(jsonPath("$.errors[0].parameter").value("documentNumber"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"zip", "pdf"})
  @DisplayName("Should explain invalid documentNumber in JSON when the client accepts anything")
  void shouldReturnJsonErrorForInvalidDocumentNumberWhenAnyTypeIsAccepted(String extension)
      throws Exception {
    mockMvc
        .perform(get(getResourcePath("invalid", extension)).accept(MediaType.ALL))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.errors[0].message").value("Invalid document number format"))
        .andExpect(jsonPath("$.errors[0].parameter").value("documentNumber"));
  }

  @Test
  void shouldReturnPdfDownload() throws Exception {
    caseLawBucket.save(this.documentNumber + "/" + this.documentNumber + ".pdf", "pdf");

    mockMvc
        .perform(get(getResourcePath("pdf")))
        .andExpectAll(
            status().isOk(),
            content().contentType(MediaType.APPLICATION_PDF),
            content().bytes("pdf".getBytes()),
            header()
                .string(
                    "Content-Disposition",
                    "attachment;filename=\"" + this.documentNumber + ".pdf\""));
  }

  @Test
  void shouldReturn404ForMissingPdf() throws Exception {
    mockMvc.perform(get(getResourcePath("KORE000000000", "pdf"))).andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("Should reject invalid documentNumber without body when the client prefers PDF")
  void shouldReturnEmptyErrorForInvalidDocumentNumberWhenPdfIsAcceptedBeforeJson()
      throws Exception {
    mockMvc
        .perform(
            get(getResourcePath("invalid", "pdf"))
                .accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().string(""));
  }

  @Test
  @DisplayName("Should explain invalid documentNumber in JSON when the client prefers JSON")
  void shouldReturnJsonErrorForInvalidDocumentNumberWhenJsonIsAcceptedBeforePdf() throws Exception {
    mockMvc
        .perform(
            get(getResourcePath("invalid", "pdf"))
                .accept(MediaType.APPLICATION_JSON, MediaType.APPLICATION_PDF))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.errors[0].message").value("Invalid document number format"));
  }

  @Test
  void shouldRejectInvalidDocumentNumberInPdfRequest() throws Exception {
    mockMvc
        .perform(get(getResourcePath("invalid", "pdf")).accept(MediaType.APPLICATION_PDF))
        .andExpect(status().isUnprocessableContent())
        .andExpect(content().string(""));
  }

  @Test
  @DisplayName("Should return 404 when using document number is not found")
  void shouldReturn404ForHtml() throws Exception {

    mockMvc
        .perform(get(getResourcePath("test", "html")).contentType(MediaType.TEXT_HTML))
        .andExpect(status().isNotFound());
  }

  @Test
  @DisplayName("Html endpoint should adapt img src paths")
  void shouldReturnHtmlWithAdaptedImgSrcAttributes() throws Exception {
    final MockHttpServletRequestBuilder requestBuilder =
        get(getResourcePath("html")).contentType(MediaType.TEXT_HTML);

    var response =
        mockMvc
            .perform(requestBuilder)
            .andExpectAll(status().isOk(), content().contentType("text/html;charset=UTF-8"))
            .andReturn();

    var document = Jsoup.parse(response.getResponse().getContentAsString());

    Element image = Objects.requireNonNull(document.body().getElementsByTag("img").first());

    final String srcInLDML = this.documentNumber + "/Attachment.png";
    String expectedSrc = "/v1/rechtsprechung/" + srcInLDML;
    assertThat(image.attr("src")).isEqualTo(expectedSrc);
  }

  @Test
  @DisplayName("Serves images via the API with correct contentType")
  void shouldReturnReferencedImageWithContentType() throws Exception {
    mockMvc
        .perform(get(getResourcePath(this.documentNumber + "/Attachment", "png")))
        .andExpectAll(status().isOk(), content().contentType(MediaType.IMAGE_PNG));
  }

  @Test
  @DisplayName("Returns 404 for disallowed image extensions")
  void shouldReturn404ForDisallowedImageExtensions() throws Exception {
    String[] disallowed = {"exe", "svg", "txt", "pdf"};
    for (String ext : disallowed) {
      mockMvc
          .perform(get(getResourcePath(this.documentNumber + "/Attachment", ext)))
          .andExpect(status().isNotFound());
    }
  }

  @Test
  @DisplayName("Returns placeholder.png if requested image does not exist")
  void shouldReturnPlaceholderIfImageMissing() throws Exception {
    byte[] expected = new ClassPathResource("placeholder.png").getInputStream().readAllBytes();

    mockMvc
        .perform(get(getResourcePath(this.documentNumber + "/NonExistent", "png")))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.IMAGE_PNG))
        .andExpect(content().bytes(expected))
        .andReturn()
        .getResponse()
        .getContentAsByteArray();
  }

  @Test
  @DisplayName("Returns 500 if placeholder.png is missing")
  void shouldReturn500IfPlaceholderMissing() throws Exception {
    try (var _ =
        Mockito.mockConstruction(
            ClassPathResource.class,
            (mock, context) ->
                when(mock.getInputStream()).thenThrow(new IOException("not found")))) {
      mockMvc
          .perform(get(getResourcePath(this.documentNumber + "/NonExistent", "png")))
          .andExpect(status().isInternalServerError());
    }
  }

  @Test
  @DisplayName("Should return changed and deleted rechtsprechung files between timestamps")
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
            get(ApiConfig.Paths.RECHTSPRECHUNG_CHANGELOGS)
                .params(MultiValueMap.fromSingleValue(Map.of("from", from, "to", to))))
        .andExpect(status().isOk())
        .andExpect(isJsonLdCompliant())
        .andExpect(jsonPath("$.changed[0].['@id']").value("/v1/rechtsprechung/file1/zip"))
        .andExpect(jsonPath("$.changed[0].['@type']").value("MediaObject"))
        .andExpect(jsonPath("$.deleted[0].['@id']").value("/v1/rechtsprechung/file2"))
        .andExpect(jsonPath("$.deleted[0].['@type']").value("Rechtsprechung"));
  }

  @Nested
  @TestPropertySource(properties = "html.serve-from-bucket.case-law=true")
  class ServeHtmlFromBucket {

    // autowired here, the enclosing instance is bound to the context without the property
    @Autowired private MockMvc mockMvc;

    @Test
    @DisplayName("Should return the html stored in the bucket")
    void shouldReturnHtmlFromBucket() throws Exception {
      String storedHtml = "<html><body><p>Vorgerendert: äöüß §</p></body></html>";
      caseLawBucket.save(documentNumber + "/" + documentNumber + ".html", storedHtml);

      mockMvc
          .perform(get(getResourcePath("html")).contentType(MediaType.TEXT_HTML))
          .andExpectAll(
              status().isOk(),
              content().contentType("text/html;charset=UTF-8"),
              content().string(storedHtml));
    }

    @Test
    @DisplayName("Should return 404 instead of transforming the xml when the html is missing")
    void shouldReturn404WhenHtmlIsMissing() throws Exception {
      mockMvc
          .perform(get(getResourcePath("html")).contentType(MediaType.TEXT_HTML))
          .andExpect(status().isNotFound());
    }
  }
}
