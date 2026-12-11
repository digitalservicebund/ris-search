package de.bund.digitalservice.ris.search.schema;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonTypeName;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.util.List;
import lombok.Builder;

/** A DTO for court decisions in a specific encoding, following schema.org naming guidelines. */
@Builder
@JsonTypeName("Decision")
public record CaseLawSearchSchema(
    @Schema(example = "KARE000000000", requiredMode = Schema.RequiredMode.REQUIRED)
        String documentNumber,
    @Schema(
            example = "ECLI:DE:FGRLP:1969:0905.IV85.68.0A",
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true)
        String ecli,
    @Schema(example = "Überschrift", nullable = true) String headline,
    @Schema(example = "Titelzeile", nullable = true) String titleLine,
    @Schema(example = "Sonstiger Langtext", nullable = true) String otherLongText,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) LocalDate decisionDate,
    @Schema(example = "BGH 123/23", requiredMode = Schema.RequiredMode.REQUIRED)
        List<String> fileNumbers,
    @Schema(example = "FG", nullable = true) String courtType,
    @Schema(example = "Berlin", nullable = true) String location,
    @Schema(example = "Urteil", nullable = true) String documentType,
    @Schema(example = "Leitsatz", nullable = true) String outline,
    @Schema(example = "Gericht", nullable = true) String judicialBody,
    // corresponds to courtKeyword
    @Schema(example = "LArbG Hamm", nullable = true) String courtName,
    @Schema(
            examples = {"Beispielentscheidung"},
            requiredMode = Schema.RequiredMode.REQUIRED)
        List<String> decisionName,
    @Schema(example = "[\"DEV-123\"]", requiredMode = Schema.RequiredMode.REQUIRED, nullable = true)
        List<String> deviatingDocumentNumber,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<DocumentEncodingSchema> encoding,
    // fields that aren't shared with CaseLawDocumentationUnit
    @Schema(
            example = "/v1/rechtsprechung/ECLI:DE:FGRLP:1969:0905.IV85.68.0A",
            requiredMode = Schema.RequiredMode.REQUIRED)
        @JsonProperty("@id")
        String id,
    @Schema(example = "de", requiredMode = Schema.RequiredMode.REQUIRED) String inLanguage)
    implements AbstractDocumentSchema, JsonldResource {

  @Override
  @Schema(example = JsonldTypes.DECISION)
  public String getType() {
    return JsonldTypes.DECISION;
  }
}
