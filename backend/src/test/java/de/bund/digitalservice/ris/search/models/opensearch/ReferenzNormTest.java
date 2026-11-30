package de.bund.digitalservice.ris.search.models.opensearch;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReferenzNormTest {

  @Test
  void toSearchTextsReturnsOneEntryPerEinzelnormWithAbkuerzungBeforeBezeichnung() {
    ReferenzNorm referenzNorm =
        ReferenzNorm.builder()
            .abkuerzung("BGB")
            .titel("Bürgerliches Gesetzbuch")
            .einzelnormen(
                List.of(
                    ReferenzNorm.Einzelnorm.builder()
                        .bezeichnung("§ 823")
                        .fassungsdatum(LocalDate.of(2002, Month.JANUARY, 2))
                        .jahr("2002")
                        .build(),
                    ReferenzNorm.Einzelnorm.builder().bezeichnung("§ 826").build()))
            .build();

    assertThat(referenzNorm.toSearchTexts())
        .containsExactly(
            "BGB § 823 02.01.2002 2002 Bürgerliches Gesetzbuch",
            "BGB § 826 Bürgerliches Gesetzbuch");
  }

  @Test
  void toSearchTextsWorksWithoutEinzelnormen() {
    ReferenzNorm referenzNorm =
        ReferenzNorm.builder().abkuerzung("BGB").titel("Bürgerliches Gesetzbuch").build();

    assertThat(referenzNorm.toSearchTexts()).containsExactly("BGB Bürgerliches Gesetzbuch");
  }
}
