package de.bund.digitalservice.ris.search.models.api.parameters;

import de.bund.digitalservice.ris.search.models.opensearch.AdministrativeDirective;
import de.bund.digitalservice.ris.search.models.opensearch.SortableField;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import java.util.Map;
import lombok.Data;
import org.jetbrains.annotations.Nullable;

/**
 * Represents the sorting parameters specifically for administrative directives in a search. This
 * class is used to define the sorting field and order for query results.
 *
 * <p>The sorting field determines the order in which the results are returned. By default, the
 * results are sorted by relevance descending, as calculated by OpenSearch.
 *
 * <p>Valid values for the sort field are: - `date`: Sort results by the date value. -
 * `documentNumber`: Sort results by the document number. - An empty value or "default": Sort
 * results by relevance descending.
 *
 * <p>To specify descending order for a field, prefix the field name with a hyphen (`-`). For
 * instance, a value of `-date` specifies sorting by date in descending order.
 */
@Data
public class AdministrativeDirectiveSortParam implements SortParam {

  private static final Map<String, AdministrativeDirective.SortableFields> SORT_FIELDS =
      Map.ofEntries(
          Map.entry("date", AdministrativeDirective.SortableFields.DATUM),
          Map.entry(SortableField.DATE_ALIAS_FIELD, AdministrativeDirective.SortableFields.DATUM),
          Map.entry("documentNumber", AdministrativeDirective.SortableFields.DOCUMENT_NUMBER));

  @Schema(
      description =
          "The field to sort the results by. Default is the relevance score calculated by OpenSearch. Valid usage of the sort field are : date and documentNumber and not setting the sort field (sort by relevance descending)."
              + "Add a leading - to set the order to descending (-date)")
  @Pattern(regexp = "^-?(|default|date|DATUM|documentNumber)$")
  @Nullable
  String sort = null;

  @Override
  public @Nullable AdministrativeDirective.SortableFields sortField(String sortName) {
    return SORT_FIELDS.get(sortName);
  }
}
