package de.bund.digitalservice.ris.search.mapper;

import de.bund.digitalservice.ris.search.models.api.parameters.SortParam;
import de.bund.digitalservice.ris.search.models.opensearch.SortableField;
import lombok.NonNull;
import org.apache.logging.log4j.util.Strings;
import org.springframework.data.domain.Sort;

/**
 * A utility class for converting sort parameters into Spring Data's {@link Sort} objects. This
 * class supports sorting by relevance and an alias for date fields, and also provides various
 * handling for null values during sorting.
 */
public class SortParamsConverter {

  private SortParamsConverter() {}

  /**
   * Translate a sort parameter to a Sort object, using the parameter's own mapping from sort names
   * to OpenSearch fields. Defaults to sort by relevance and date in case of an empty value.
   *
   * @param sortParam sort parameter to sort by combined with relevance
   * @return returns the sort together with document relevance
   * @throws IllegalArgumentException if the sort name is not supported by the sort parameter
   */
  public static @NonNull Sort buildSort(@NonNull SortParam sortParam) {
    String sort = sortParam.getSort();

    Sort relevance = Sort.by(Sort.Order.desc("_score").nullsLast());
    if (Strings.isEmpty(sort) || sort.equalsIgnoreCase("default")) {
      Sort defaultSort = Sort.by(Sort.Order.desc(SortableField.DATE_ALIAS_FIELD).nullsLast());
      return relevance.and(defaultSort);
    }

    Sort.Direction direction;
    String sortName;
    if (sort.startsWith("-")) {
      sortName = sort.substring(1);
      direction = Sort.Direction.DESC;
    } else {
      sortName = sort;
      direction = Sort.Direction.ASC;
    }

    SortableField field = sortParam.sortFields().get(sortName);
    if (field == null) {
      throw new IllegalArgumentException("Unsupported sort field: " + sortName);
    }

    Sort.Order order = new Sort.Order(direction, field.fieldName()).nullsLast();

    return Sort.by(order).and(relevance);
  }
}
