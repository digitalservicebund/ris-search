package de.bund.digitalservice.ris.search.models.opensearch;

import de.bund.digitalservice.ris.search.models.opensearch.common.SearchTextConvertible;
import de.bund.digitalservice.ris.search.utils.DateUtils;
import de.bund.digitalservice.ris.search.utils.MappingUtils;
import java.time.LocalDate;
import java.util.List;
import lombok.Builder;

/** A norm referenced by another document, mapped from ris:referenzNorm. */
@Builder
public record ReferenzNorm(String abkuerzung, String titel, List<Einzelnorm> einzelnormen) {

  /**
   * Returns one search text per Einzelnorm. The abbreviation is placed directly before each
   * designation, so that phrase queries like "BGB § 826" match every cited provision.
   *
   * @return the search texts, or a single one without provision if no Einzelnorm is cited
   */
  public List<String> toSearchTexts() {
    if (einzelnormen == null || einzelnormen.isEmpty()) {
      return List.of(MappingUtils.joinNonBlank(abkuerzung, titel));
    }
    return einzelnormen.stream()
        .map(einzelnorm -> MappingUtils.joinNonBlank(abkuerzung, einzelnorm.toSearchText(), titel))
        .toList();
  }

  /** A single cited provision of the referenced norm (ris:einzelnorm). */
  @Builder
  public record Einzelnorm(String bezeichnung, LocalDate fassungsdatum, String jahr)
      implements SearchTextConvertible {

    @Override
    public String toSearchText() {
      return MappingUtils.joinNonBlank(
          bezeichnung, DateUtils.toGermanDateString(fassungsdatum), jahr);
    }
  }
}
