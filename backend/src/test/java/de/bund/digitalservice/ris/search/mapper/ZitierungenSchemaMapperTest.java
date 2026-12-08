package de.bund.digitalservice.ris.search.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import de.bund.digitalservice.ris.search.models.opensearch.common.Gericht;
import de.bund.digitalservice.ris.search.models.opensearch.zitierungen.Fundstelle;
import de.bund.digitalservice.ris.search.models.opensearch.zitierungen.Richtung;
import de.bund.digitalservice.ris.search.models.opensearch.zitierungen.ZitierungLiteraturSelbststaendig;
import de.bund.digitalservice.ris.search.models.opensearch.zitierungen.ZitierungLiteraturUnselbststaendig;
import de.bund.digitalservice.ris.search.models.opensearch.zitierungen.ZitierungRechtsprechung;
import de.bund.digitalservice.ris.search.models.opensearch.zitierungen.ZitierungVerwaltungsvorschrift;
import de.bund.digitalservice.ris.search.schema.FundstelleSchema;
import de.bund.digitalservice.ris.search.schema.GerichtSchema;
import de.bund.digitalservice.ris.search.schema.PeriodikumSchema;
import de.bund.digitalservice.ris.search.schema.ZitierungLiteraturSelbststaendigSchema;
import de.bund.digitalservice.ris.search.schema.ZitierungLiteraturUnselbststaendigSchema;
import de.bund.digitalservice.ris.search.schema.ZitierungRechtsprechungSchema;
import de.bund.digitalservice.ris.search.schema.ZitierungRichtung;
import de.bund.digitalservice.ris.search.schema.ZitierungVerwaltungsvorschriftSchema;
import java.time.LocalDate;
import java.time.Month;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ZitierungenSchemaMapperTest {

  @Test
  @DisplayName("Maps a Zitierung Literatur selbstständig to its schema")
  void mapsLiteraturSelbststaendig() {
    var zitierung =
        ZitierungLiteraturSelbststaendig.builder()
            .richtung(Richtung.AKTIV)
            .referenzUri("ris:/literatur/KSLS071671727")
            .dokumentnummer("KSLS071671727")
            .autor("Arnauld, Andreas von")
            .titel("Die Freiheitsrechte und ihre Schranken")
            .veroeffentlichungsjahr("1999")
            .build();

    assertThat(ZitierungenSchemaMapper.fromDomain(zitierung))
        .isEqualTo(
            ZitierungLiteraturSelbststaendigSchema.builder()
                .richtung(ZitierungRichtung.AKTIV)
                .referenzUri("ris:/literatur/KSLS071671727")
                .dokumentnummer("KSLS071671727")
                .autor("Arnauld, Andreas von")
                .titel("Die Freiheitsrechte und ihre Schranken")
                .veroeffentlichungsjahr("1999")
                .build());
  }

  @Test
  @DisplayName("Maps a Zitierung Literatur unselbstständig to its schema")
  void mapsLiteraturUnselbststaendig() {
    var zitierung =
        ZitierungLiteraturUnselbststaendig.builder()
            .richtung(Richtung.AKTIV)
            .referenzUri("ris:/literatur/STLU991393280")
            .dokumentnummer("STLU991393280")
            .autor("Schmidt-Liebig")
            .dokumenttyp("Aufsatz")
            .fundstelle(
                Fundstelle.builder()
                    .periodikum("Information StW")
                    .periodikumTitel("Die Information über Steuer und Wirtschaft")
                    .zitatstelle("1999, 641")
                    .fundstellenTyp("nichtamtlich")
                    .build())
            .build();

    assertThat(ZitierungenSchemaMapper.fromDomain(zitierung))
        .isEqualTo(
            ZitierungLiteraturUnselbststaendigSchema.builder()
                .richtung(ZitierungRichtung.AKTIV)
                .referenzUri("ris:/literatur/STLU991393280")
                .dokumentnummer("STLU991393280")
                .autor("Schmidt-Liebig")
                .dokumenttyp("Aufsatz")
                .fundstelle(
                    FundstelleSchema.builder()
                        .periodikum(
                            PeriodikumSchema.builder()
                                .abkuerzung("Information StW")
                                .titel("Die Information über Steuer und Wirtschaft")
                                .build())
                        .zitatstelle("1999, 641")
                        .fundstellenTyp("nichtamtlich")
                        .build())
                .build());
  }

  @Test
  @DisplayName("Maps a Zitierung Rechtsprechung to its schema")
  void mapsRechtsprechung() {
    var zitierung =
        ZitierungRechtsprechung.builder()
            .richtung(Richtung.AKTIV)
            .referenzUri("ris:/rechtsprechung/BVRE100338409")
            .dokumentnummer("BVRE100338409")
            .artDerZitierung("Vergleiche")
            .gericht(
                Gericht.builder()
                    .gerichtstyp("VerfGH")
                    .gerichtsort("München")
                    .gerichtsbarkeit("Verfassungsgerichtsbarkeit")
                    .spruchkoerper("1. Senat")
                    .sitzDerAussenstelle("Nürnberg")
                    .build())
            .entscheidungsdatum(LocalDate.of(1983, Month.DECEMBER, 2))
            .dokumenttyp("Beschluss")
            .aktenzeichen("Vf. 94-VI-81")
            .fundstelle(
                Fundstelle.builder()
                    .periodikum("BayVBl")
                    .periodikumTitel("Bayerische Verwaltungsblätter")
                    .zitatstelle("1984, 15")
                    .build())
            .build();

    assertThat(ZitierungenSchemaMapper.fromDomain(zitierung))
        .isEqualTo(
            ZitierungRechtsprechungSchema.builder()
                .richtung(ZitierungRichtung.AKTIV)
                .referenzUri("ris:/rechtsprechung/BVRE100338409")
                .dokumentnummer("BVRE100338409")
                .artDerZitierung("Vergleiche")
                .gericht(
                    GerichtSchema.builder()
                        .gerichtstyp("VerfGH")
                        .gerichtsort("München")
                        .gerichtsbarkeit("Verfassungsgerichtsbarkeit")
                        .spruchkoerper("1. Senat")
                        .sitzDerAussenstelle("Nürnberg")
                        .build())
                .entscheidungsdatum(LocalDate.of(1983, Month.DECEMBER, 2))
                .dokumenttyp("Beschluss")
                .aktenzeichen("Vf. 94-VI-81")
                .fundstelle(
                    FundstelleSchema.builder()
                        .periodikum(
                            PeriodikumSchema.builder()
                                .abkuerzung("BayVBl")
                                .titel("Bayerische Verwaltungsblätter")
                                .build())
                        .zitatstelle("1984, 15")
                        .build())
                .build());
  }

  @Test
  @DisplayName("Maps a Zitierung Verwaltungsvorschrift to its schema")
  void mapsVerwaltungsvorschrift() {
    var zitierung =
        ZitierungVerwaltungsvorschrift.builder()
            .richtung(Richtung.PASSIV)
            .referenzUri("ris:/verwaltungsvorschrift/KSNR008561615")
            .dokumentnummer("KSNR008561615")
            .artDerZitierung("Vergleiche")
            .jurisAbkuerzung("VR VDR 1997-12-04 5883")
            .fundstelle(
                Fundstelle.builder()
                    .periodikum("MittLVA Oberfr")
                    .periodikumTitel(
                        "Mitteilungen der Landesversicherungsanstalt Oberfranken und Mittelfranken")
                    .zitatstelle("1997, 538-539")
                    .build())
            .build();

    assertThat(ZitierungenSchemaMapper.fromDomain(zitierung))
        .isEqualTo(
            ZitierungVerwaltungsvorschriftSchema.builder()
                .richtung(ZitierungRichtung.PASSIV)
                .referenzUri("ris:/verwaltungsvorschrift/KSNR008561615")
                .dokumentnummer("KSNR008561615")
                .artDerZitierung("Vergleiche")
                .jurisAbkuerzung("VR VDR 1997-12-04 5883")
                .fundstelle(
                    FundstelleSchema.builder()
                        .periodikum(
                            PeriodikumSchema.builder()
                                .abkuerzung("MittLVA Oberfr")
                                .titel(
                                    "Mitteilungen der Landesversicherungsanstalt Oberfranken und Mittelfranken")
                                .build())
                        .zitatstelle("1997, 538-539")
                        .build())
                .build());
  }

  @Test
  @DisplayName("Maps a Fundstelle without Periodikum to a schema without Periodikum")
  void mapsFundstelleWithoutPeriodikum() {
    var zitierung =
        ZitierungLiteraturUnselbststaendig.builder()
            .richtung(Richtung.PASSIV)
            .fundstelle(Fundstelle.builder().zitatstelle("1999, 641").build())
            .build();

    assertThat(ZitierungenSchemaMapper.fromDomain(zitierung).fundstelle())
        .isEqualTo(FundstelleSchema.builder().zitatstelle("1999, 641").build());
  }

  @Test
  @DisplayName("Maps a Zitierung without Richtung, Gericht and Fundstelle to a sparse schema")
  void mapsZitierungWithoutOptionalFields() {
    var zitierung = ZitierungRechtsprechung.builder().dokumentnummer("JURE100074208").build();

    assertThat(ZitierungenSchemaMapper.fromDomain(zitierung))
        .isEqualTo(ZitierungRechtsprechungSchema.builder().dokumentnummer("JURE100074208").build());
  }
}
