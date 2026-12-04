package de.bund.digitalservice.ris.search.models.api.parameters;

import de.bund.digitalservice.ris.search.models.opensearch.SortableField;
import org.jetbrains.annotations.Nullable;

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
   * Looks up the OpenSearch field for an accepted sort name (without a leading {@code -}).
   * Implementations narrow the return type to the sortable fields of their entity. Not named as a
   * getter so that it is not exposed as a request parameter.
   *
   * @param sortName the sort name as given in the request, without direction prefix
   * @return the sortable OpenSearch field, or {@code null} if the sort name is not supported
   */
  @Nullable
  SortableField sortField(String sortName);
}
