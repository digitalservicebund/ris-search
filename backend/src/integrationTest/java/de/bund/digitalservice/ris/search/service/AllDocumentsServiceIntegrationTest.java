package de.bund.digitalservice.ris.search.service;

import static org.assertj.core.api.Assertions.assertThat;

import de.bund.digitalservice.ris.search.config.ApiConfig;
import de.bund.digitalservice.ris.search.config.ContainersIntegrationBase;
import de.bund.digitalservice.ris.search.controller.api.testData.CaseLawTestData;
import de.bund.digitalservice.ris.search.controller.api.testData.LiteratureTestData;
import de.bund.digitalservice.ris.search.controller.api.testData.NormsTestData;
import de.bund.digitalservice.ris.search.controller.api.testData.TestDataGenerator;
import de.bund.digitalservice.ris.search.mapper.DocumentResponseMapper;
import de.bund.digitalservice.ris.search.models.api.parameters.UniversalSearchParams;
import de.bund.digitalservice.ris.search.models.opensearch.AbstractSearchEntity;
import de.bund.digitalservice.ris.search.models.opensearch.CaseLawDocumentationUnit;
import de.bund.digitalservice.ris.search.models.opensearch.Norm;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Pageable;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchPage;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AllDocumentsServiceIntegrationTest extends ContainersIntegrationBase {

  @BeforeEach
  void setUpSearchControllerApiTest() {
    cleanup();
  }

  @Test
  @DisplayName("Two different court names match each other")
  void courtSynonymTest() {
    caseLawRepository.save(CaseLawTestData.simple("caselaw1", "Bundessozialgericht"));
    caseLawRepository.save(CaseLawTestData.simple("caselaw2", "no match"));
    saveSimpleNorm("norm1", "Bundessozialgericht");
    saveSimpleNorm("norm2", "other no match");
    List<AbstractSearchEntity> searchResults = searchAll("BSG");
    List<String> caselaws = TestDataGenerator.getCaseLawIds(searchResults);
    List<String> norms = TestDataGenerator.getNormIds(searchResults);
    assertThat(caselaws).containsExactly("caselaw1");
    assertThat(norms).containsExactly("ExpressionPrefixnorm1");
  }

  @Test
  @DisplayName("Synonyms in the golem thesaurus match each other")
  void golemThesaurusSynonymTest() {
    caseLawRepository.save(CaseLawTestData.simple("caselaw1", "Abgasreduzierend"));
    caseLawRepository.save(CaseLawTestData.simple("caselaw2", "no match"));
    saveSimpleNorm("norm1", "Abgasreduzierend");
    saveSimpleNorm("norm2", "other no match");
    List<AbstractSearchEntity> searchResults = searchAll("Abgas reduzierend");
    List<String> caselaws = TestDataGenerator.getCaseLawIds(searchResults);
    List<String> norms = TestDataGenerator.getNormIds(searchResults);
    assertThat(caselaws).containsExactly("caselaw1");
    assertThat(norms).containsExactly("ExpressionPrefixnorm1");
  }

  @Test
  @DisplayName("Synonyms should match even with different standard suffixes")
  void synonymWithStemmingMatchTest() {
    // expected matches
    caseLawRepository.save(CaseLawTestData.simple("caselaw1", "Abgasreduzierend"));
    caseLawRepository.save(CaseLawTestData.simple("caselaw2", "Abgasreduzierende"));
    // eser is not a standard suffix and is not expected to match
    caseLawRepository.save(CaseLawTestData.simple("caselaw3", "Abgasreduzierendeser"));
    // es is a standard suffix
    List<AbstractSearchEntity> searchResults = searchAll("Abgas reduzierendes");
    List<String> caselawIds = TestDataGenerator.getCaseLawIds(searchResults);
    assertThat(caselawIds).containsExactlyInAnyOrder("caselaw1", "caselaw2");
  }

  @Test
  @DisplayName("Three Different Document kinds are all found")
  void threeDifferentDocumentKindsAreAllFoundTest() {
    caseLawRepository.save(CaseLawTestData.simple("caselaw1", "urlaub"));
    literatureRepository.save(LiteratureTestData.simple("literature1", "urlaub"));
    saveSimpleNorm("norm1", "urlaub");
    List<AbstractSearchEntity> searchResults = searchAll("urlaub");
    List<String> caselawIds = TestDataGenerator.getCaseLawIds(searchResults);
    assertThat(caselawIds).containsExactlyInAnyOrder("caselaw1");
    List<String> literatureIds = TestDataGenerator.getLiteratureIds(searchResults);
    assertThat(literatureIds).containsExactlyInAnyOrder("literature1");
    List<String> normIds = TestDataGenerator.getNormIds(searchResults);
    assertThat(normIds).containsExactlyInAnyOrder("ExpressionPrefixnorm1");
  }

  @Test
  @DisplayName("titles are not fragmented in textMatches")
  void titlesAreNotFragmentedInTheHighlighter() {
    CaseLawDocumentationUnit unit =
        CaseLawDocumentationUnit.builder()
            .id("IDXXX")
            .caseFacts("Test")
            .headline("this headline. Should not - be fragmented.")
            .build();
    caseLawRepository.save(unit);

    SearchPage<AbstractSearchEntity> searchResult =
        allDocumentsService.simpleSearchAllDocuments(
            UniversalSearchParams.builder().searchTerm("be fragmented").build(),
            Pageable.ofSize(10),
            null);
    var collection =
        DocumentResponseMapper.fromDomain(
            searchResult, ApiConfig.Paths.DOCUMENT, "https://example.com/v1/context.jsonld");

    String expectedTextMatch =
        "this headline. Should not - <mark>be</mark> <mark>fragmented</mark>.";
    assertThat(collection.member().getFirst().textMatches())
        .anyMatch(m -> expectedTextMatch.equals(m.text()));
  }

  @Test
  @DisplayName("a targeted article is at the top of the results")
  void aTargetedArticleIsAtTheTopOfResults() {
    // GIVEN : 2 norms each with 3 articles where norm2 ranks higher for the search "§ 3 StVO blah"
    // norm2 ranks higher because both norms contain all 4 tokens (passed filtering logic), and have
    // the same tokens in the same fields, except norm2 has 3 in the abbreviation and norm1 only has
    // it in an article name. Abbreviation is boosted more than article name.
    Norm norm1 =
        NormsTestData.buildTestNorm(
            "StVO",
            List.of("§ 1", "§ 2", "§ 3"),
            List.of("blah", "blah", "§ paragraph paragraf article artikel art abs"));
    Norm norm2 =
        NormsTestData.buildTestNorm(
            "StVO AusnV 3 3",
            List.of("Eingangsformel", "§ 1", "§ 2"),
            List.of("blah", "blah", "§ paragraph paragraf article artikel art abs"));
    normsRepository.saveAll(List.of(norm1, norm2));
    // check norm2 actually ranks higher to make sure this logic doesn't silently fail later
    var allDocs = searchAll("§ 3 StVO blah");
    assertThat(allDocs.getFirst().getId()).isEqualTo(norm2.getId());

    // WHEN : we search various targeted article searches, THEN : it makes norm1 rank on top
    assertThat(searchAll("§ 3 StVO").getFirst().getId()).isEqualTo(norm1.getId());
    assertThat(searchAll("3 StVO").getFirst().getId()).isEqualTo(norm1.getId());
    assertThat(searchAll("3 StVO § paragraph paragraf article artikel art abs").getFirst().getId())
        .isEqualTo(norm1.getId());
  }

  List<AbstractSearchEntity> searchAll(String searchTerm) {
    return searchAllHit(searchTerm).get().map(SearchHit::getContent).toList();
  }

  SearchPage<AbstractSearchEntity> searchAllHit(String searchTerm) {
    return allDocumentsService.simpleSearchAllDocuments(
        UniversalSearchParams.builder().searchTerm(searchTerm).build(),
        Pageable.ofSize(10000),
        null);
  }

  void saveSimpleNorm(String id, String content) {
    Norm theNorm = NormsTestData.buildTestNorm(id, List.of("Article 1"), List.of(content));
    normsRepository.save(theNorm);
    articlesRepository.saveAll(theNorm.getArticles());
  }
}
