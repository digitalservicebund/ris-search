package de.bund.digitalservice.ris.search.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import de.bund.digitalservice.ris.search.models.api.parameters.UniversalSortParam;
import de.bund.digitalservice.ris.search.models.opensearch.Norm;
import de.bund.digitalservice.ris.search.models.opensearch.SortableField;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.data.domain.Sort;

// For all sort requests we expect all parameters to have nulls last
class SortParamsConverterTest {

  private static final Sort RELEVANCE = Sort.by(Sort.Order.desc("_score").nullsLast());

  private static UniversalSortParam universal(String sort) {
    UniversalSortParam param = new UniversalSortParam();
    param.setSort(sort);
    return param;
  }

  @ParameterizedTest
  @ValueSource(strings = {"default", "", "null"})
  void defaultSortUsesScoreThenDatumField(String value) {
    if (value.equals("null")) {
      value = null;
    }

    Sort result = SortParamsConverter.buildSort(universal(value));

    Sort expected =
        RELEVANCE.and(Sort.by(Sort.Order.desc(SortableField.DATE_ALIAS_FIELD).nullsLast()));
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void dateSortUsesDatumFieldThenScore() {
    Sort result = SortParamsConverter.buildSort(universal("date"));

    Sort expected =
        Sort.by(Sort.Order.asc(SortableField.DATE_ALIAS_FIELD).nullsLast()).and(RELEVANCE);
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void reverseDateSortUsesDatumFieldThenScore() {
    Sort result = SortParamsConverter.buildSort(universal("-date"));

    Sort expected =
        Sort.by(Sort.Order.desc(SortableField.DATE_ALIAS_FIELD).nullsLast()).and(RELEVANCE);
    assertThat(result).isEqualTo(expected);
  }

  @Test
  void usesTranslationOfSortParam() {
    Sort result = SortParamsConverter.buildSort(universal("-temporalCoverageFrom"));

    Sort expected =
        Sort.by(Sort.Order.desc(Norm.Fields.ENTRY_INTO_FORCE_DATE).nullsLast()).and(RELEVANCE);
    assertThat(result).isEqualTo(expected);
  }
}
