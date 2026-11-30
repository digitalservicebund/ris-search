package de.bund.digitalservice.ris.search.models.opensearch;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReferenzNormTest {

  @Test
  void toSearchTextJoinsAllPropertiesIncludingEinzelnormen() {
    ReferenzNorm referenzNorm =
        ReferenzNorm.builder()
            .abkuerzung("BGB")
            .titel("Bürgerliches Gesetzbuch")
            .einzelnormen(
                List.of(
                    ReferenzNorm.Einzelnorm.builder()
                        .bezeichnung("§ 823")
                        .fassungsdatum(LocalDate.of(2002, 1, 2))
                        .jahr("2002")
                        .build(),
                    ReferenzNorm.Einzelnorm.builder().bezeichnung("§ 826").build()))
            .build();

    assertThat(referenzNorm.toSearchText())
        .isEqualTo("BGB Bürgerliches Gesetzbuch § 823 02.01.2002 2002 § 826");
  }

  @Test
  void toSearchTextWorksWithoutEinzelnormen() {
    ReferenzNorm referenzNorm = ReferenzNorm.builder().abkuerzung("BGB").build();

    assertThat(referenzNorm.toSearchText()).isEqualTo("BGB");
  }
}
