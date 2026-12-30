package de.bund.digitalservice.ris.search.models.ldml.caselaw;

import static org.assertj.core.api.Assertions.assertThat;

import de.bund.digitalservice.ris.search.models.ldml.Fundstelle;
import de.bund.digitalservice.ris.search.models.ldml.Periodikum;
import org.junit.jupiter.api.Test;

class ImplicitReferenceTest {

  private static Fundstelle fundstelle(String abkuerzung, String zitatstelle, String typ) {
    Periodikum periodikum = new Periodikum();
    periodikum.setAbkuerzung(abkuerzung);

    Fundstelle fundstelle = new Fundstelle();
    fundstelle.setPeriodikum(periodikum);
    fundstelle.setZitatstelle(zitatstelle);
    fundstelle.setFundstellenTyp(typ);
    return fundstelle;
  }

  @Test
  void getAmtlicheFundstelleFormattedReturnsFormattedCitationOnlyWhenOfficial() {
    ImplicitReference reference = new ImplicitReference();
    reference.setFundstelle(fundstelle("BGHSt", "67, 273-284", "amtlich"));

    assertThat(reference.getAmtlicheFundstelleFormatted()).isEqualTo("BGHSt 67, 273-284");
    assertThat(reference.getNichtamtlicheFundstelleFormatted()).isNull();
  }

  @Test
  void getNichtamtlicheFundstelleFormattedReturnsFormattedCitationOnlyWhenNonOfficial() {
    ImplicitReference reference = new ImplicitReference();
    reference.setFundstelle(fundstelle("DStR", "2023, 1430-1435", "nichtamtlich"));

    assertThat(reference.getNichtamtlicheFundstelleFormatted()).isEqualTo("DStR 2023, 1430-1435");
    assertThat(reference.getAmtlicheFundstelleFormatted()).isNull();
  }

  @Test
  void fundstelleGettersReturnNullWhenNoFundstelleIsPresent() {
    ImplicitReference reference = new ImplicitReference();

    assertThat(reference.getAmtlicheFundstelleFormatted()).isNull();
    assertThat(reference.getNichtamtlicheFundstelleFormatted()).isNull();
  }
}
