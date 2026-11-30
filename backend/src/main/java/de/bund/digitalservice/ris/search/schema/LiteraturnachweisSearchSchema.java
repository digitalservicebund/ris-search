package de.bund.digitalservice.ris.search.schema;

import com.fasterxml.jackson.annotation.JsonProperty;
import de.bund.digitalservice.ris.search.xsd.RISSchema;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;

/**
 * API schema representing a Literaturnachweis (selbstständige or unselbstständige Literatur) in
 * JSON-LD format. Field names follow the elements of the literature LDML they are taken from.
 */
@Builder
public record LiteraturnachweisSearchSchema(
    @Schema(example = "KALU000000000", requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("@id")
        String id,
    @Schema(example = "de", requiredMode = Schema.RequiredMode.REQUIRED) String inLanguage,
    @RISSchema(
            name = "ris:dokumentnummer",
            example = "KALU000000000",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String dokumentnummer,
    @RISSchema(
            name = "ris:veroeffentlichungsJahre",
            example = "[\"2014\", \"2024-09\"]",
            requiredMode = Schema.RequiredMode.REQUIRED)
        List<String> veroeffentlichungsJahre,
    @RISSchema(
            name = "ris:dokumenttypen",
            example = "[\"Auf\"]",
            requiredMode = Schema.RequiredMode.REQUIRED)
        List<String> dokumenttypen,
    @RISSchema(
            name = "ris:fundstelle",
            example = "[\"BUV, 1982, 123-123\"]",
            requiredMode = Schema.RequiredMode.REQUIRED)
        List<String> fundstellenUnselbstaendig,
    @RISSchema(
            name = "ris:fundstelleSelbststaendig",
            example = "[\"50 Jahre Betriebs-Berater, 1987, 123-456\"]",
            requiredMode = Schema.RequiredMode.REQUIRED)
        List<String> fundstellenSelbstaendig,
    @Schema(description = "Haupttitel") String haupttitel,
    @Schema(description = "Dokumentarischer Titel") String dokumentarischerTitel,
    @RISSchema(
            name = "ris:verfasserListe",
            example = "[\"Musterfrau, Sabine\"]",
            requiredMode = Schema.RequiredMode.REQUIRED)
        List<String> verfasser,
    @RISSchema(
            name = "ris:mitarbeiterListe",
            example = "[\"Mustermann, Max\"]",
            requiredMode = Schema.RequiredMode.REQUIRED)
        List<String> mitarbeiter,
    @Schema(
            description = "Literaturtyp",
            example = "uli",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String literaturtyp,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<DocumentEncodingSchema> encoding)
    implements AbstractDocumentSchema, JsonldResource {

  @Override
  @Schema(example = JsonldTypes.LITERATURNACHWEIS)
  public String getType() {
    return JsonldTypes.LITERATURNACHWEIS;
  }
}
