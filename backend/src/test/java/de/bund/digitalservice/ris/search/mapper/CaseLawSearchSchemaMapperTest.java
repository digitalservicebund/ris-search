package de.bund.digitalservice.ris.search.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import de.bund.digitalservice.ris.search.config.ApiConfig;
import de.bund.digitalservice.ris.search.models.opensearch.AbstractSearchEntity;
import de.bund.digitalservice.ris.search.models.opensearch.CaseLawDocumentationUnit;
import de.bund.digitalservice.ris.search.schema.CaseLawSearchSchema;
import de.bund.digitalservice.ris.search.schema.CollectionSchema;
import de.bund.digitalservice.ris.search.schema.SearchMemberSchema;
import java.time.Duration;
import java.time.LocalDate;
import java.time.Month;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHitSupport;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.SearchHitsImpl;
import org.springframework.data.elasticsearch.core.SearchPage;
import org.springframework.data.elasticsearch.core.TotalHitsRelation;

class CaseLawSearchSchemaMapperTest {

  @Test
  @DisplayName("correctly maps a single Page")
  void fromDomainPage() {
    var element =
        CaseLawDocumentationUnit.builder()
            .id("id1")
            .documentNumber("BRR RRR RRR R1")
            .ecli("some-ecli")
            .build();
    SearchHit<CaseLawDocumentationUnit> searchHit =
        new SearchHit<>("1", "1", "routing", 1, null, null, null, null, null, null, element);
    SearchHits<CaseLawDocumentationUnit> searchHits =
        new SearchHitsImpl<>(
            1,
            TotalHitsRelation.EQUAL_TO,
            1,
            Duration.of(10, ChronoUnit.SECONDS),
            null,
            null,
            List.of(searchHit),
            null,
            null,
            null);
    SearchPage<CaseLawDocumentationUnit> source =
        SearchHitSupport.searchPageFor(searchHits, PageRequest.of(0, 1));

    CollectionSchema<SearchMemberSchema<CaseLawSearchSchema>> destination =
        CaseLawSearchSchemaMapper.fromSearchPage(source, "jsonldContext");
    CaseLawSearchSchema expectedItem = destination.member().get(0).item();
    assertThat(expectedItem.documentNumber()).isEqualTo(element.documentNumber());
    assertThat(destination.totalItems()).isEqualTo(1);
    assertThat(destination.totalItems()).isEqualTo(destination.member().size());
    assertThat(destination.id()).startsWith(ApiConfig.Paths.RECHTSPRECHUNG);
    assertThat(destination.context()).isEqualTo("jsonldContext");
  }

  @Test
  @DisplayName("has correct links to other pages if the result set has more than one page")
  void fromDomainPageMultiple() {
    int pageSize = 5;
    int lastPageSize = 3;

    IntFunction<SearchHit<AbstractSearchEntity>> buildItem =
        index ->
            new SearchHit<>(
                String.valueOf(index),
                String.valueOf(index),
                "routing",
                1,
                null,
                null,
                null,
                null,
                null,
                null,
                (AbstractSearchEntity)
                    CaseLawDocumentationUnit.builder().documentNumber("doc-" + index).build());

    var firstPageContents = IntStream.range(0, pageSize).mapToObj(buildItem).toList();
    var middlePageContents = IntStream.range(pageSize, pageSize * 2).mapToObj(buildItem).toList();
    var lastPageContents =
        IntStream.range(pageSize * 2, pageSize * 2 + lastPageSize).mapToObj(buildItem).toList();

    int total = firstPageContents.size() + middlePageContents.size() + lastPageContents.size();

    var firstPageImpl = createSearchPage(firstPageContents, 0, pageSize, total);
    CollectionSchema<SearchMemberSchema<CaseLawSearchSchema>> firstPage =
        CaseLawSearchSchemaMapper.fromSearchPage(firstPageImpl, "jsonldContext");

    var middlePageImpl = createSearchPage(middlePageContents, 1, pageSize, total);
    CollectionSchema<SearchMemberSchema<CaseLawSearchSchema>> middlePage =
        CaseLawSearchSchemaMapper.fromSearchPage(middlePageImpl, "jsonldContext");

    var lastPageImpl = createSearchPage(lastPageContents, 2, pageSize, total);
    CollectionSchema<SearchMemberSchema<CaseLawSearchSchema>> lastPage =
        CaseLawSearchSchemaMapper.fromSearchPage(lastPageImpl, "jsonldContext");

    String prefix = ApiConfig.Paths.RECHTSPRECHUNG + "/doc-";

    assertThat(getItemId(firstPage, 0)).isEqualTo(prefix + "0");
    assertThat(getItemId(firstPage, firstPage.member().size() - 1)).isEqualTo(prefix + "4");

    assertThat(getItemId(middlePage, 0)).isEqualTo(prefix + "5");
    assertThat(getItemId(middlePage, middlePage.member().size() - 1)).isEqualTo(prefix + "9");

    assertThat(getItemId(lastPage, 0)).isEqualTo(prefix + "10");
    assertThat(getItemId(lastPage, lastPage.member().size() - 1)).isEqualTo(prefix + "12");

    assertThat(firstPage.member().size()).isEqualTo(firstPageContents.size());
    assertThat(middlePage.member().size()).isEqualTo(middlePageContents.size());
    assertThat(lastPage.member().size()).isEqualTo(lastPageContents.size());

    assertThat(firstPage.totalItems()).isEqualTo(total);
    assertThat(middlePage.totalItems()).isEqualTo(total);
    assertThat(lastPage.totalItems()).isEqualTo(total);

    // all IDs should point to case law resources
    assertThat(firstPage.id()).startsWith(ApiConfig.Paths.RECHTSPRECHUNG);
    assertThat(middlePage.id()).startsWith(ApiConfig.Paths.RECHTSPRECHUNG);
    assertThat(lastPage.id()).startsWith(ApiConfig.Paths.RECHTSPRECHUNG);
  }

  @Test
  void fromDomain() {

    CaseLawDocumentationUnit docUnit =
        CaseLawDocumentationUnit.builder()
            .id("id")
            .documentNumber("docNumber")
            .ecli("ecli")
            .headline("headline")
            .titleLine("title line")
            .otherLongText("other longtext")
            .decisionDate(LocalDate.of(2026, Month.JANUARY, 1))
            .fileNumbers(List.of("n1", "n2"))
            .courtType("courtType")
            .location("location")
            .documentType("documentType")
            .outline("outline")
            .judicialBody("judicialBody")
            .decisionName(List.of("decisionName"))
            .deviatingDocumentNumber(List.of("deviatingDocumentNumber"))
            .courtKeyword("courtKeyword")
            .build();

    String expectedPath = ApiConfig.Paths.RECHTSPRECHUNG + "/" + "docNumber";
    CaseLawSearchSchema expected =
        CaseLawSearchSchema.builder()
            .id(expectedPath)
            .inLanguage("de")
            .documentNumber("docNumber")
            .ecli("ecli")
            .headline("headline")
            .titleLine("title line")
            .otherLongText("other longtext")
            .decisionDate(LocalDate.of(2026, Month.JANUARY, 1))
            .fileNumbers(List.of("n1", "n2"))
            .courtType("courtType")
            .location("location")
            .documentType("documentType")
            .outline("outline")
            .judicialBody("judicialBody")
            .decisionName(List.of("decisionName"))
            .deviatingDocumentNumber(List.of("deviatingDocumentNumber"))
            .courtName("courtKeyword")
            .encoding(
                EncodingSchemaFactory.caseLawEncodingSchemas(
                    ApiConfig.Paths.RECHTSPRECHUNG, "docNumber"))
            .build();

    assertThat(CaseLawSearchSchemaMapper.fromDomain(docUnit)).isEqualTo(expected);
  }

  @Test
  void convertTextmatchKeys() {
    var searchHit =
        new SearchHit<>(
            "my-index",
            "1",
            null,
            1.0f,
            null,
            Map.of("snake_case.text", List.of("match")),
            Map.of(),
            null,
            null,
            null,
            CaseLawDocumentationUnit.builder().documentNumber("docNr").build());

    var list = CaseLawSearchSchemaMapper.getTextMatches(searchHit);
    assertThat(list.getFirst().name()).isEqualTo("snakeCase");
  }

  private SearchPage<AbstractSearchEntity> createSearchPage(
      List<SearchHit<AbstractSearchEntity>> searchHits, int pageNumber, int pageSize, int total) {
    return SearchHitSupport.searchPageFor(
        new SearchHitsImpl<>(
            total,
            TotalHitsRelation.EQUAL_TO,
            1,
            Duration.of(10, ChronoUnit.SECONDS),
            null,
            null,
            searchHits,
            null,
            null,
            null),
        PageRequest.of(pageNumber, pageSize));
  }

  private String getItemId(
      CollectionSchema<SearchMemberSchema<CaseLawSearchSchema>> page, int index) {
    return (page.member().get(index).item()).id();
  }
}
