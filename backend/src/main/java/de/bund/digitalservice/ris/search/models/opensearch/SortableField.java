package de.bund.digitalservice.ris.search.models.opensearch;

/**
 * An OpenSearch field that search results can be sorted by. Each entity offers its sortable fields
 * as an enum implementing this interface, so that sort mappings can only point at fields of the
 * matching entity. Only keyword and date fields belong here: sorting on an analysed text field
 * fails in OpenSearch.
 */
public interface SortableField {

  /**
   * A universal search alias field, defined in every index template, that points to the document
   * type specific date field, like decision date.
   */
  String DATE_ALIAS_FIELD = "DATUM";

  /**
   * @return the field name in the OpenSearch index
   */
  String getFieldName();
}
