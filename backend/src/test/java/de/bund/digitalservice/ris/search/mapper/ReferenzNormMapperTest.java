package de.bund.digitalservice.ris.search.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import de.bund.digitalservice.ris.search.models.ldml.Einzelnorm;
import de.bund.digitalservice.ris.search.models.opensearch.ReferenzNorm;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReferenzNormMapperTest {

  @Test
  void mapsReferenzNormWithAllFields() {
    Einzelnorm einzelnorm = new Einzelnorm();
    einzelnorm.setBezeichnung("§ 823");
    einzelnorm.setFassungsdatum("2002-01-02");
    einzelnorm.setJahr("2002");
    de.bund.digitalservice.ris.search.models.ldml.ReferenzNorm ldmlReferenzNorm =
        new de.bund.digitalservice.ris.search.models.ldml.ReferenzNorm();
    ldmlReferenzNorm.setAbkuerzung("BGB");
    ldmlReferenzNorm.setTitel("Bürgerliches Gesetzbuch");
    ldmlReferenzNorm.setEinzelnorm(List.of(einzelnorm));

    assertThat(ReferenzNormMapper.map(ldmlReferenzNorm))
        .isEqualTo(
            ReferenzNorm.builder()
                .abkuerzung("BGB")
                .titel("Bürgerliches Gesetzbuch")
                .einzelnormen(
                    List.of(
                        ReferenzNorm.Einzelnorm.builder()
                            .bezeichnung("§ 823")
                            .fassungsdatum(LocalDate.of(2002, Month.JANUARY, 2))
                            .jahr("2002")
                            .build()))
                .build());
  }

  @Test
  void mapsReferenzNormWithoutEinzelnormen() {
    de.bund.digitalservice.ris.search.models.ldml.ReferenzNorm ldmlReferenzNorm =
        new de.bund.digitalservice.ris.search.models.ldml.ReferenzNorm();
    ldmlReferenzNorm.setAbkuerzung("BGB");

    assertThat(ReferenzNormMapper.map(ldmlReferenzNorm))
        .isEqualTo(ReferenzNorm.builder().abkuerzung("BGB").build());
  }
}
