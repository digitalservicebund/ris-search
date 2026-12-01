package de.bund.digitalservice.ris.search.mapper;

import de.bund.digitalservice.ris.search.models.ldml.Einzelnorm;
import de.bund.digitalservice.ris.search.models.opensearch.ReferenzNorm;
import de.bund.digitalservice.ris.search.utils.DateUtils;
import de.bund.digitalservice.ris.search.utils.MappingUtils;

/** Maps a norm reference of a case law LDML document to {@link ReferenzNorm}. */
final class ReferenzNormMapper {

  private ReferenzNormMapper() {}

  static ReferenzNorm map(de.bund.digitalservice.ris.search.models.ldml.ReferenzNorm referenzNorm) {
    return ReferenzNorm.builder()
        .abkuerzung(referenzNorm.getAbkuerzung())
        .titel(referenzNorm.getTitel())
        .einzelnormen(
            MappingUtils.mapList(referenzNorm.getEinzelnorm(), ReferenzNormMapper::mapEinzelnorm))
        .build();
  }

  private static ReferenzNorm.Einzelnorm mapEinzelnorm(Einzelnorm einzelnorm) {
    return ReferenzNorm.Einzelnorm.builder()
        .bezeichnung(einzelnorm.getBezeichnung())
        .fassungsdatum(DateUtils.nullSafeParseyyyyMMdd(einzelnorm.getFassungsdatum()))
        .jahr(einzelnorm.getJahr())
        .build();
  }
}
