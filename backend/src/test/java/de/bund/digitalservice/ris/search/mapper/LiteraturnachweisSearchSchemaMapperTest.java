package de.bund.digitalservice.ris.search.mapper;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.bund.digitalservice.ris.search.config.ApiConfig;
import de.bund.digitalservice.ris.search.models.opensearch.AbstractSearchEntity;
import de.bund.digitalservice.ris.search.models.opensearch.Literature;
import de.bund.digitalservice.ris.search.schema.CollectionSchema;
import de.bund.digitalservice.ris.search.schema.JsonldTypes;
import de.bund.digitalservice.ris.search.schema.LiteraturnachweisSearchSchema;
import de.bund.digitalservice.ris.search.schema.SearchMemberSchema;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHitSupport;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.SearchHitsImpl;
import org.springframework.data.elasticsearch.core.SearchPage;
import org.springframework.data.elasticsearch.core.TotalHitsRelation;

class LiteraturnachweisSearchSchemaMapperTest {

  @Test
  @DisplayName("correctly maps a single Page")
  void fromDomainPage() {
    var literature =
        Literature.builder().id("XXLU000000001").documentNumber("XXLU000000001").build();

    SearchHit<Literature> searchHit =
        new SearchHit<>("1", "1", "routing", 1, null, null, null, null, null, null, literature);
    SearchHits<Literature> searchHits =
        new SearchHitsImpl<>(
            1,
            TotalHitsRelation.EQUAL_TO,
            1,
            Duration.of(3, ChronoUnit.SECONDS),
            null,
            "",
            List.of(searchHit),
            null,
            null,
            null);
    SearchPage<Literature> source =
        SearchHitSupport.searchPageFor(searchHits, PageRequest.of(0, 1));

    CollectionSchema<SearchMemberSchema<LiteraturnachweisSearchSchema>> destination =
        LiteraturnachweisSearchSchemaMapper.fromSearchPage(source, "jsonLdContext");
    LiteraturnachweisSearchSchema expectedItem = destination.member().getFirst().item();
    assertEquals(literature.documentNumber(), expectedItem.dokumentnummer());
    assertEquals(1, destination.totalItems());
    assertEquals(destination.member().size(), destination.totalItems());
    assertTrue(destination.id().startsWith(ApiConfig.Paths.LITERATURE));
    assertThat(destination.context()).isEqualTo("jsonLdContext");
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
                    Literature.builder().documentNumber("XXLU-" + index).build());

    var firstPageContents = IntStream.range(0, pageSize).mapToObj(buildItem).toList();
    var middlePageContents = IntStream.range(pageSize, pageSize * 2).mapToObj(buildItem).toList();
    var lastPageContents =
        IntStream.range(pageSize * 2, pageSize * 2 + lastPageSize).mapToObj(buildItem).toList();

    int total = firstPageContents.size() + middlePageContents.size() + lastPageContents.size();

    var firstPageImpl = createSearchPage(firstPageContents, 0, pageSize, total);
    CollectionSchema<SearchMemberSchema<LiteraturnachweisSearchSchema>> firstPage =
        LiteraturnachweisSearchSchemaMapper.fromSearchPage(firstPageImpl, "jsonLdContext");

    var middlePageImpl = createSearchPage(middlePageContents, 1, pageSize, total);
    CollectionSchema<SearchMemberSchema<LiteraturnachweisSearchSchema>> middlePage =
        LiteraturnachweisSearchSchemaMapper.fromSearchPage(middlePageImpl, "jsonLdContext");

    var lastPageImpl = createSearchPage(lastPageContents, 2, pageSize, total);
    CollectionSchema<SearchMemberSchema<LiteraturnachweisSearchSchema>> lastPage =
        LiteraturnachweisSearchSchemaMapper.fromSearchPage(lastPageImpl, "jsonLdContext");

    String prefix = ApiConfig.Paths.LITERATURE + "/XXLU-";

    assertEquals(prefix + "0", getItemId(firstPage, 0));
    assertEquals(prefix + "4", getItemId(firstPage, firstPage.member().size() - 1));

    assertEquals(prefix + "5", getItemId(middlePage, 0));
    assertEquals(prefix + "9", getItemId(middlePage, middlePage.member().size() - 1));

    assertEquals(prefix + "10", getItemId(lastPage, 0));
    assertEquals(prefix + "12", getItemId(lastPage, lastPage.member().size() - 1));

    assertEquals(firstPageContents.size(), firstPage.member().size());
    assertEquals(middlePageContents.size(), middlePage.member().size());
    assertEquals(lastPageContents.size(), lastPage.member().size());

    assertEquals(total, firstPage.totalItems());
    assertEquals(total, middlePage.totalItems());
    assertEquals(total, lastPage.totalItems());

    // all IDs should point to literature resources
    assertTrue(firstPage.id().startsWith(ApiConfig.Paths.LITERATURE));
    assertTrue(middlePage.id().startsWith(ApiConfig.Paths.LITERATURE));
    assertTrue(lastPage.id().startsWith(ApiConfig.Paths.LITERATURE));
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
            Literature.builder().documentNumber("docNr").build());

    var list = LiteraturnachweisSearchSchemaMapper.getTextMatches(searchHit);
    assertThat(list.getFirst().name()).isEqualTo("snakeCase");
  }

  private SearchPage<AbstractSearchEntity> createSearchPage(
      List<SearchHit<AbstractSearchEntity>> searchHits, int pageNumber, int pageSize, int total) {
    return SearchHitSupport.searchPageFor(
        new SearchHitsImpl<>(
            total,
            TotalHitsRelation.EQUAL_TO,
            1,
            Duration.of(3, ChronoUnit.SECONDS),
            null,
            "",
            searchHits,
            null,
            null,
            null),
        PageRequest.of(pageNumber, pageSize));
  }

  private String getItemId(
      CollectionSchema<SearchMemberSchema<LiteraturnachweisSearchSchema>> page, int index) {
    return (page.member().get(index).item()).id();
  }

  @Test
  @DisplayName("Correctly maps attributes")
  void fromDomainSingle() {
    var literature =
        Literature.builder()
            .id("XXLU000000001")
            .documentNumber("XXLU000000001")
            .yearsOfPublication(List.of("1979", "2004-09"))
            .documentTypes(List.of("Auf"))
            .fundstellenUnselbststaendig(List.of("BUV, 1982, 123-123"))
            .fundstellenSelbststaendig(List.of("50 Jahre Betriebs-Berater, 1987, 123-456"))
            .normReferences(List.of("GG, Art 6 Abs 2 S 1, 1949-05-23"))
            .mainTitle("Hauptüberschrift")
            .mainTitleAdditions("Zusatz zur Hauptüberschrift")
            .documentaryTitle("Dokumentarischer Titel")
            .authors(List.of("Musterfrau, Sabine"))
            .collaborators(List.of("Mustermann, Max"))
            .originators(List.of("FOO"))
            .conferenceNotes(List.of("Internationaler Kongress 2025, Berlin, GER"))
            .languages(List.of("deu", "eng"))
            .shortReport("Kurzreferat")
            .outline("Gliederung")
            .founder(List.of("founder"))
            .editors(List.of("editor"))
            .edition("edition")
            .publisherInformation(List.of("publishing house"))
            .publisherOrganizations(List.of("publisher organization"))
            .publisherPersons(List.of("publisher person"))
            .internationalIdentifiers(List.of("ISBN XXXX"))
            .universityNotes(List.of("university note"))
            .volumes(List.of("volume 1", "volume 2"))
            .build();

    LiteraturnachweisSearchSchema expected =
        LiteraturnachweisSearchSchema.builder()
            .id("/v1/literature/XXLU000000001")
            .dokumentnummer("XXLU000000001")
            .veroeffentlichungsJahre(List.of("1979", "2004-09"))
            .dokumenttypen(List.of("Auf"))
            .fundstellenUnselbstaendig(List.of("BUV, 1982, 123-123"))
            .fundstellenSelbstaendig(List.of("50 Jahre Betriebs-Berater, 1987, 123-456"))
            .haupttitel("Hauptüberschrift")
            .dokumentarischerTitel("Dokumentarischer Titel")
            .verfasser(List.of("Musterfrau, Sabine"))
            .mitarbeiter(List.of("Mustermann, Max"))
            .literaturtyp("uli")
            .encoding(EncodingSchemaFactory.documentEncodingSchemas("/v1/literature/XXLU000000001"))
            .build();

    LiteraturnachweisSearchSchema actual =
        LiteraturnachweisSearchSchemaMapper.fromDomain(literature);

    Assertions.assertThat(actual).isEqualTo(expected);
    assertThat(actual.getType()).isEqualTo(JsonldTypes.LITERATURNACHWEIS);
  }
}
