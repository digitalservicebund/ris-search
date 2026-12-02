package de.bund.digitalservice.ris.search.models.api.parameters;

import de.bund.digitalservice.ris.search.models.opensearch.CaseLawDocumentationUnit;
import de.bund.digitalservice.ris.search.models.opensearch.Norm;
import de.bund.digitalservice.ris.search.models.opensearch.SortableField;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import java.util.Map;
import lombok.Data;
import org.jetbrains.annotations.Nullable;

/**
 * This class represents the sorting parameters for universal search queries.
 *
 * <p>The `sort` field specifies the attribute by which the results should be sorted. By default,
 * results are sorted based on the relevance score calculated by OpenSearch.
 *
 * <p>Valid values for the `sort` field include the following: - "date": Sort by date. -
 * "temporalCoverageFrom": Sort by the start of the temporal coverage. - "legislationIdentifier":
 * Sort by legislation identifier. - "courtName": Sort by court name. - "documentNumber": Sort by
 * the document number. - Not setting the `sort` field or using "default": Sort by descending
 * relevance.
 *
 * <p>To sort in descending order for any field, prefix the field with a `-` (e.g., `-date`).
 */
@Data
public class UniversalSortParam implements SortParam {

  private static final Map<String, SortableField> SORT_FIELDS =
      Map.ofEntries(
          Map.entry("date", CaseLawDocumentationUnit.SortableFields.DATUM),
          Map.entry(SortableField.DATE_ALIAS_FIELD, CaseLawDocumentationUnit.SortableFields.DATUM),
          Map.entry("courtName", CaseLawDocumentationUnit.SortableFields.COURT_NAME),
          Map.entry("documentNumber", CaseLawDocumentationUnit.SortableFields.DOCUMENT_NUMBER),
          Map.entry("temporalCoverageFrom", Norm.SortableFields.ENTRY_INTO_FORCE_DATE),
          Map.entry("legislationIdentifier", Norm.SortableFields.WORK_ELI));

  @Schema(
      description =
          "The field to sort the results by. Default is the relevance score calculated by OpenSearch. Valid usage of the sort field are : date, temporalCoverageFrom, legislationIdentifier, courtName, documentNumber and not setting the sort field (sort by relevance descending)."
              + "Add a leading - to set the order to descending (-date)")
  @Pattern(
      regexp =
          "^-?(|default|date|DATUM|courtName|documentNumber|temporalCoverageFrom|legislationIdentifier)$")
  @Nullable
  String sort = null;

  @Override
  public @Nullable SortableField sortField(String sortName) {
    return SORT_FIELDS.get(sortName);
  }
}
