package de.bund.digitalservice.ris.search.models.opensearch;

import static org.assertj.core.api.Assertions.assertThat;

import de.bund.digitalservice.ris.search.models.opensearch.common.Gericht;
import java.time.LocalDate;
import java.time.Month;
import org.junit.jupiter.api.Test;

class VorgehendeEntscheidungTest {

  @Test
  void toSearchTextJoinsAllPartsWithGermanDate() {
    VorgehendeEntscheidung entscheidung =
        VorgehendeEntscheidung.builder()
            .referenzUri("uri-is-not-searchable")
            .dokumentnummer("KORE300002025")
            .gericht(Gericht.builder().gerichtstyp("LG").gerichtsort("Hamburg").build())
            .entscheidungsdatum(LocalDate.of(2020, Month.JANUARY, 1))
            .dokumenttyp("Urteil")
            .aktenzeichen("2 K 5/18")
            .build();

    assertThat(entscheidung.toSearchText())
        .isEqualTo("KORE300002025 LG Hamburg 01.01.2020 Urteil 2 K 5/18");
  }

  @Test
  void toSearchTextSkipsMissingParts() {
    VorgehendeEntscheidung entscheidung =
        VorgehendeEntscheidung.builder().aktenzeichen("2 K 5/18").build();

    assertThat(entscheidung.toSearchText()).isEqualTo("2 K 5/18");
  }
}
