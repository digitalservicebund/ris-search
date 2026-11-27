package de.bund.digitalservice.ris.search.models.opensearch;

import static org.assertj.core.api.Assertions.assertThat;

import de.bund.digitalservice.ris.search.models.opensearch.common.Gericht;
import java.time.LocalDate;
import java.time.Month;
import org.junit.jupiter.api.Test;

class NachgehendeEntscheidungTest {

  @Test
  void toSearchTextJoinsAllPartsWithGermanDates() {
    NachgehendeEntscheidung entscheidung =
        NachgehendeEntscheidung.builder()
            .art("anhängig")
            .referenzUri("uri-is-not-searchable")
            .dokumentnummer("JURE100074208")
            .gericht(Gericht.builder().gerichtstyp("BGH").build())
            .entscheidungsdatum(LocalDate.of(2022, Month.OCTOBER, 1))
            .mitteilungsdatum(LocalDate.of(2022, Month.NOVEMBER, 15))
            .dokumenttyp("Beschluss")
            .aktenzeichen("VI ZR 1/22")
            .vermerk("Revision zurückgenommen")
            .build();

    assertThat(entscheidung.toSearchText())
        .isEqualTo(
            "anhängig JURE100074208 BGH 01.10.2022 15.11.2022 Beschluss VI ZR 1/22 Revision"
                + " zurückgenommen");
  }

  @Test
  void toSearchTextSkipsMissingParts() {
    NachgehendeEntscheidung entscheidung =
        NachgehendeEntscheidung.builder().art("nachgehend").aktenzeichen("VI ZR 1/22").build();

    assertThat(entscheidung.toSearchText()).isEqualTo("nachgehend VI ZR 1/22");
  }
}
