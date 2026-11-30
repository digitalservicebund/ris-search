package de.bund.digitalservice.ris.search.models.api.parameters;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import lombok.Data;
import org.jetbrains.annotations.Nullable;

/**
 * Sorting parameters for Literaturnachweis search queries.
 *
 * <p>Sort names are the field names of {@link
 * de.bund.digitalservice.ris.search.schema.LiteraturnachweisSearchSchema} (plus the universal
 * {@code DATUM} alias), so that clients sort by the same names they receive in the response.
 *
 * <p>To sort in descending order, prepend a `-` to the field name (e.g., `-DATUM`).
 */
@Data
public class LiteraturnachweisSortParam {

  /** Allowed sort values. Keeping english date and default for backwards compatibility. */
  public static final String SORT_PATTERN = "^-?(|default|date|datum|DATUM|dokumentnummer)$";

  @Schema(
      description =
          "The field to sort the results by. Default is the relevance score calculated by OpenSearch. Valid usage of the sort field are: DATUM and dokumentnummer and not setting the sort field (sort by relevance descending). "
              + "Add a leading - to set the order to descending (-DATUM)")
  @Pattern(regexp = SORT_PATTERN)
  @Nullable
  String sort = null;
}
