package de.bund.digitalservice.ris.search.mapper;

import static org.assertj.core.api.Assertions.assertThat;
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
import java.util.stream.IntStream;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHitSupport;
import org.springframework.data.elasticsearch.core.SearchHitsImpl;
import org.springframework.data.elasticsearch.core.SearchPage;
import org.springframework.data.elasticsearch.core.TotalHitsRelation;

class LiteraturnachweisSearchSchemaMapperTest {

  @Test
  @DisplayName("correctly maps a single Page")
  void fromDomainPage() {
    CollectionSchema<SearchMemberSchema<LiteraturnachweisSearchSchema>> destination =
        LiteraturnachweisSearchSchemaMapper.fromSearchPage(
            createSearchPage(List.of(literatureHit("XXLU000000001")), 0, 1, 1), "jsonLdContext");
    LiteraturnachweisSearchSchema expectedItem = destination.member().getFirst().item();
    assertEquals("XXLU000000001", expectedItem.dokumentnummer());
    assertEquals(1, destination.totalItems());
    assertEquals(destination.member().size(), destination.totalItems());
    assertTrue(destination.id().startsWith(ApiConfig.Paths.LITERATURNACHWEISE));
    assertThat(destination.context()).isEqualTo("jsonLdContext");
  }

  @ParameterizedTest(name = "page {0}")
  @ValueSource(ints = {0, 1, 2})
  @DisplayName("correctly maps each page of a result set with more than one page")
  void fromDomainPageWithMultiplePages(int pageIndex) {
    int pageSize = 5;
    int total = 13;
    int from = pageIndex * pageSize;
    int to = Math.min(from + pageSize, total);

    var hits = IntStream.range(from, to).mapToObj(i -> literatureHit("XXLU-" + i)).toList();

    var page =
        LiteraturnachweisSearchSchemaMapper.fromSearchPage(
            createSearchPage(hits, pageIndex, pageSize, total), "jsonLdContext");

    assertThat(page.id())
        .isEqualTo(
            ApiConfig.Paths.LITERATURNACHWEISE + "?pageIndex=" + pageIndex + "&size=" + pageSize);
    assertThat(page.totalItems()).isEqualTo(total);
    assertThat(page.member())
        .extracting(member -> member.item().id())
        .containsExactlyElementsOf(
            IntStream.range(from, to)
                .mapToObj(i -> ApiConfig.Paths.LITERATURNACHWEISE + "/XXLU-" + i)
                .toList());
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

  private static SearchHit<AbstractSearchEntity> literatureHit(String documentNumber) {
    return new SearchHit<>(
        null,
        null,
        null,
        1,
        null,
        null,
        null,
        null,
        null,
        null,
        Literature.builder().documentNumber(documentNumber).build());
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
            .id(ApiConfig.Paths.LITERATURNACHWEISE + "/XXLU000000001")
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
            .encoding(
                EncodingSchemaFactory.documentEncodingSchemas(
                    ApiConfig.Paths.LITERATURNACHWEISE + "/XXLU000000001"))
            .build();

    LiteraturnachweisSearchSchema actual =
        LiteraturnachweisSearchSchemaMapper.fromDomain(literature);

    Assertions.assertThat(actual).isEqualTo(expected);
    assertThat(actual.getType()).isEqualTo(JsonldTypes.LITERATURNACHWEIS);
  }
}
