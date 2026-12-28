package de.bund.digitalservice.ris.search.controller.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.either;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesRegex;
import static org.hamcrest.Matchers.oneOf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import de.bund.digitalservice.ris.SharedTestConstants;
import de.bund.digitalservice.ris.TestJsonUtils;
import de.bund.digitalservice.ris.search.config.ApiConfig;
import de.bund.digitalservice.ris.search.config.ContainersIntegrationBase;
import de.bund.digitalservice.ris.search.controller.api.testData.CaseLawTestData;
import de.bund.digitalservice.ris.search.controller.api.testData.NormsTestData;
import de.bund.digitalservice.ris.search.models.opensearch.CaseLawDocumentationUnit;
import de.bund.digitalservice.ris.search.models.opensearch.Literature;
import de.bund.digitalservice.ris.search.service.IndexNormsService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import org.apache.commons.collections4.IteratorUtils;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SuppressWarnings("unchecked")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AllDocumentsSearchControllerApiIntegrationTest extends ContainersIntegrationBase {

  @Autowired private MockMvc mockMvc;
  @Autowired private IndexNormsService indexNormsService;

  @BeforeEach
  void setup() {
    clearRepositoryData();
    loadDefaultEntites();
  }

  @Test
  void shouldSetJsonLdContext() throws Exception {
    mockMvc
        .perform(get(ApiConfig.Paths.DOCUMENT).contentType(MediaType.APPLICATION_JSON))
        .andExpectAll(
            status().isOk(), jsonPath("$['@context']", endsWith(ApiConfig.Paths.JSONLD_CONTEXT)));
  }

  @Test
  void shouldReturnCorrectResultForFilterSearch() throws Exception {
    String query = "?searchTerm=Test";

    mockMvc
        .perform(get(ApiConfig.Paths.DOCUMENT + query).contentType(MediaType.APPLICATION_JSON))
        .andExpectAll(
            status().isOk(),
            jsonPath("$.member", hasSize(4)),
            jsonPath(
                "$.member[*].textMatches[*].name",
                everyItem(
                    either(
                            oneOf(
                                "name",
                                "headnote",
                                "otherHeadnote",
                                "caseFacts",
                                "headline",
                                "titleLine",
                                "outline",
                                "longText",
                                "otherLongText",
                                "dissentingOpinion",
                                "decisionGrounds",
                                "fileNumbers",
                                "shortReport"))
                        .or(matchesRegex("§ \\d .+")))));
  }

  @Test
  void shouldReturnTextMatchForFileNumber() throws Exception {
    String fileNumber = CaseLawTestData.allDocuments.getFirst().fileNumbers().getFirst();
    String query = "?searchTerm=" + fileNumber;

    mockMvc
        .perform(get(ApiConfig.Paths.DOCUMENT + query).contentType(MediaType.APPLICATION_JSON))
        .andExpectAll(
            status().isOk(),
            jsonPath(
                "$.member[0].textMatches[?(@.name == 'fileNumbers')].text",
                contains("<mark>IX</mark> <mark>ZR</mark> <mark>100</mark>/<mark>10</mark>")));
  }

  @Test
  void shouldReturnCorrectResultForSearchWithDateRangeFilter() throws Exception {
    final String query = "?dateFrom=2025-02-02&dateTo=2025-11-01";
    mockMvc
        .perform(get(ApiConfig.Paths.DOCUMENT + query).contentType(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.member", hasSize(2)))
        .andExpect(jsonPath("$.member[0]['item'].abbreviation", Matchers.is("TeG")))
        .andExpect(jsonPath("$.member[1]['item'].documentNumber", Matchers.is("BFRE000157359")));
  }

  @Test
  void shouldReturnCorrectResultForSearchWithDateLtFilter() throws Exception {
    final String url = ApiConfig.Paths.DOCUMENT + "?searchTerm=Test&dateTo=2025-11-01";
    mockMvc
        .perform(get(url).contentType(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath("$.member", hasSize(2)))
        .andExpect(jsonPath("$.member[*].item.documentNumber", containsInAnyOrder("BFRE000087655")))
        .andExpect(jsonPath("$.member[*].item.abbreviation", containsInAnyOrder("TeG")));
  }

  @ParameterizedTest
  @CsvSource({
    "documentNumber, 10, $.member[*].item.documentNumber",
    "-documentNumber, 10, $.member[*].item.documentNumber",
    "courtName, 7, $.member[*].item.courtName",
    "-courtName, 7, $.member[*].item.courtName"
  })
  void shouldReturnCorrectOrdering(String sortParam, int expectedCount, String jsonPattern)
      throws Exception {
    String url = ApiConfig.Paths.DOCUMENT + String.format("?sort=%s", sortParam);

    DocumentContext json =
        JsonPath.parse(
            mockMvc
                .perform(get(url).contentType(MediaType.APPLICATION_JSON))
                .andReturn()
                .getResponse()
                .getContentAsString());
    assertThat(json.read("$.member.length()", Integer.class)).isEqualTo(expectedCount);
    String actual = String.join(";", json.read(jsonPattern, List.class));

    List<CaseLawDocumentationUnit> allCaseLaw =
        IteratorUtils.toList(caseLawRepository.findAll().iterator());
    List<Literature> allLiterature =
        IteratorUtils.toList(literatureRepository.findAll().iterator());

    List<String> expected = new ArrayList<>();
    if (sortParam.endsWith("documentNumber")) {
      expected.addAll(allCaseLaw.stream().map(CaseLawDocumentationUnit::documentNumber).toList());
      expected.addAll(allLiterature.stream().map(Literature::documentNumber).toList());
    } else if (sortParam.endsWith("courtName")) {
      expected.addAll(allCaseLaw.stream().map(CaseLawDocumentationUnit::courtKeyword).toList());
    }
    Collections.sort(expected);
    if (sortParam.startsWith("-")) {
      expected = expected.reversed();
    }
    assertThat(actual).isEqualTo(String.join(";", expected));
  }

  @ParameterizedTest
  @CsvSource({"date", "-date", "''"})
  void shouldReturnCorrectDateOrdering(String sortParam) throws Exception {
    long expectedCount = allDocCount();
    String url = ApiConfig.Paths.DOCUMENT + String.format("?sort=%s", sortParam);

    var result =
        TestJsonUtils.parseJsonResult(
            mockMvc
                .perform(get(url).contentType(MediaType.APPLICATION_JSON))
                .andReturn()
                .getResponse()
                .getContentAsString());
    List<String> actualDates = TestJsonUtils.getDates(result);
    assertThat(result.totalItems()).isEqualTo(expectedCount);

    List<String> expected = getAllRepositoryEntityDates();
    Collections.sort(expected);
    if (sortParam.startsWith("-")) {
      expected = expected.reversed();
    }

    assertThat(actualDates).containsExactlyInAnyOrderElementsOf(expected);
  }

  @Test
  void invalidSortParameter() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.DOCUMENT + "?sort=invalidsortparameter")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpect(
            content()
                .json(
                    """
                        {
                          "errors": [
                            {
                              "code": "invalid_parameter_value",
                              "message":"must match \\"^-?(|default|date|DATUM|courtName|documentNumber|temporalCoverageFrom|legislationIdentifier)$\\"",
                              "parameter": "sort"
                            }
                          ]
                        }
                    """));
  }

  private static Stream<Arguments> specialCharactersArguments() {
    return Stream.of(
        Arguments.of("§ 4 TBestG", "BFRE000107055"), Arguments.of("1.000 €", "BFRE000087655"));
  }

  @ParameterizedTest
  @MethodSource("specialCharactersArguments")
  void testSpecialCharacters(String searchTerm, String expectedDocumentNumber) throws Exception {
    String query = "?searchTerm=" + searchTerm;

    mockMvc
        .perform(get(ApiConfig.Paths.DOCUMENT + query).contentType(MediaType.APPLICATION_JSON))
        .andExpect(
            jsonPath("$.member[0].item.documentNumber", Matchers.is(expectedDocumentNumber)));
  }

  @Test
  void testForStopWords() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.DOCUMENT
                    + "?searchTerm=Leitsatz mit ein paar Wörtern und Ergänzungen")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpectAll(
            status().isOk(),
            jsonPath("$.member", hasSize(1)),
            jsonPath("$.member[0].item.documentNumber", Matchers.is("BFRE000107055")));
  }

  @Test
  void testForExceededPageSize() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.DOCUMENT
                    + "?searchTerm=Leitsatz mit ein paar Wörtern und Ergänzungen&size=301&pageIndex=0")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpectAll(
            status().is(422),
            jsonPath("$.errors[0].code", Matchers.is("invalid_parameter_value")),
            jsonPath("$.errors[0].parameter", Matchers.is("size")),
            jsonPath("$.errors[0].message", Matchers.is("size must not exceed 300")));
  }

  @Test
  void testForZeroPageSize() throws Exception {
    mockMvc
        .perform(
            get(ApiConfig.Paths.DOCUMENT
                    + "?searchTerm=Leitsatz mit ein paar Wörtern und Ergänzungen&size=0&pageIndex=0")
                .contentType(MediaType.APPLICATION_JSON))
        .andExpectAll(
            status().is(422),
            jsonPath("$.errors[0].code", Matchers.is("invalid_parameter_value")),
            jsonPath("$.errors[0].parameter", Matchers.is("size")),
            jsonPath("$.errors[0].message", Matchers.is("size must be at least 1")));
  }

  @Test
  void shouldReturnMostRelevantExpressionForADay() throws Exception {
    addNormXmlFiles(NormsTestData.s102WorkExpressions);
    indexNormsService.reindexAll(SharedTestConstants.TIMESTAMP_2024_01_01_AS_STRING);

    // A date where 1 expression was in force returns that expression
    JsonPath.parse(
        mockMvc
            .perform(
                get(ApiConfig.Paths.DOCUMENT
                        + "?searchTerm=eli/bund/bgbl-1/1991/s102"
                        + "&mostRelevantOn=1991-06-01")
                    .contentType(MediaType.APPLICATION_JSON))
            .andExpectAll(
                status().isOk(),
                jsonPath("$.member", hasSize(1)),
                jsonPath(
                    "$.member[0].item.legislationIdentifier",
                    equalTo("eli/bund/bgbl-1/1991/s102/1991-01-01/1/deu"))));
  }

  @Test
  void shouldReturnAllExpressions() throws Exception {
    addNormXmlFiles(NormsTestData.s102WorkExpressions);
    indexNormsService.reindexAll(SharedTestConstants.TIMESTAMP_2024_01_01_AS_STRING);

    // A date where 1 expression was in force returns that expression
    JsonPath.parse(
        mockMvc
            .perform(
                get(ApiConfig.Paths.DOCUMENT + "?searchTerm=eli/bund/bgbl-1/1991/s102")
                    .contentType(MediaType.APPLICATION_JSON))
            .andExpectAll(
                status().isOk(),
                jsonPath("$.member", hasSize(3)),
                jsonPath(
                    "$.member[0].item.legislationIdentifier",
                    equalTo("eli/bund/bgbl-1/1991/s102/1991-01-01/1/deu")),
                jsonPath(
                    "$.member[1].item.legislationIdentifier",
                    equalTo("eli/bund/bgbl-1/1991/s102/2050-01-01/1/deu")),
                jsonPath(
                    "$.member[2].item.legislationIdentifier",
                    equalTo("eli/bund/bgbl-1/1991/s102/2020-01-01/1/deu"))));
  }
}
