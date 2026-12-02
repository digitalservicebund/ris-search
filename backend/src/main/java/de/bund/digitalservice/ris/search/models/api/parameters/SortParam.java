package de.bund.digitalservice.ris.search.models.api.parameters;

import de.bund.digitalservice.ris.search.models.opensearch.SortableField;
import java.util.Map;

/**
 * A sort request parameter that knows how to translate its own accepted sort names into OpenSearch
 * field names.
 */
public interface SortParam {

  /**
   * @return the raw sort value as supplied by the client, optionally prefixed with {@code -} for
   *     descending order
   */
  String getSort();

  /**
   * The accepted sort names (without a leading {@code -}) mapped to the OpenSearch field they sort
   * by. Implementations narrow the value type to the sortable fields of their entity. Not named as
   * a getter so that it is not exposed as a request parameter.
   *
   * @return mapping from sort name to sortable OpenSearch field
   */
  Map<String, ? extends SortableField> sortFields();
}
