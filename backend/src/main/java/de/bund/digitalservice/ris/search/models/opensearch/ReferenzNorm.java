package de.bund.digitalservice.ris.search.models.opensearch;

import de.bund.digitalservice.ris.search.models.opensearch.common.SearchTextConvertible;
import de.bund.digitalservice.ris.search.utils.DateUtils;
import de.bund.digitalservice.ris.search.utils.MappingUtils;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import lombok.Builder;

/** A norm referenced by another document, mapped from ris:referenzNorm. */
@Builder
public record ReferenzNorm(String abkuerzung, String titel, List<Einzelnorm> einzelnormen)
    implements SearchTextConvertible {

  @Override
  public String toSearchText() {
    Stream<String> einzelnormTexts =
        einzelnormen == null ? Stream.empty() : einzelnormen.stream().map(Einzelnorm::toSearchText);
    return MappingUtils.joinNonBlank(
        Stream.concat(Stream.of(abkuerzung, titel), einzelnormTexts).toArray(String[]::new));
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
