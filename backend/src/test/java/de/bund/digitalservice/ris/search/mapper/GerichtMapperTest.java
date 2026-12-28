package de.bund.digitalservice.ris.search.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import de.bund.digitalservice.ris.search.models.ldml.RisGericht;
import de.bund.digitalservice.ris.search.models.ldml.Spruchkoerper;
import de.bund.digitalservice.ris.search.models.opensearch.common.Gericht;
import org.junit.jupiter.api.Test;

class GerichtMapperTest {

  @Test
  void mapsGerichtWithAllFields() {
    RisGericht risGericht =
        RisGericht.builder()
            .gerichtstyp("BFH")
            .gerichtsort("München")
            .gerichtsbarkeit("Finanzgerichtsbarkeit")
            .spruchkoerper(Spruchkoerper.builder().value("1. Senat").build())
            .sitzDerAussenstelle("Kassel")
            .build();

    Gericht gericht = GerichtMapper.map(risGericht);

    assertThat(gericht)
        .isEqualTo(
            Gericht.builder()
                .gerichtstyp("BFH")
                .gerichtsort("München")
                .gerichtsbarkeit("Finanzgerichtsbarkeit")
                .spruchkoerper("1. Senat")
                .sitzDerAussenstelle("Kassel")
                .build());
  }

  @Test
  void mapsGerichtWithoutSpruchkoerper() {
    Gericht gericht = GerichtMapper.map(RisGericht.builder().gerichtstyp("BGH").build());

    assertThat(gericht).isEqualTo(Gericht.builder().gerichtstyp("BGH").build());
  }

  @Test
  void returnsNullWithoutGericht() {
    assertThat(GerichtMapper.map(null)).isNull();
  }
}
