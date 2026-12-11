package de.bund.digitalservice.ris.search.schema;

import com.fasterxml.jackson.annotation.JsonProperty;
import de.bund.digitalservice.ris.search.config.ApiConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import org.jetbrains.annotations.Nullable;

/**
 * Representation of a legislative expression schema, designed to encapsulate metadata about a
 * specific expression or version of a legislative document. This is aligned with schema.org
 * definitions and the ELI ontology, allowing for structured representation of legislative data.
 *
 * <p>The class includes identifiers, temporal coverage, legal force status, table of contents,
 * parts, and encodings related to a legislative expression. It provides a foundation for working
 * with legislative data across various contexts.
 *
 * <p>Annotations such as `@JsonldType` and `@Schema` are used to accord semantic and documentation
 * support. Components like `workExample` in other legislative schemas may use this schema for
 * contextual linking.
 *
 * <p>Fields:
 *
 * <p>- `id`: Unique identifier for the legislative expression, typically an ELI-compliant URI. -
 * `legislationIdentifier`: Identifier for the legislative expression, usually derived from its
 * underlying ELI. - `temporalCoverage`: Defines the relevant time period using ISO 8601 time
 * interval format. - `legislationLegalForce`: Indicates whether the expression is currently in
 * force. Values may include "in force", "not in force", or "partially in force". -
 * `tableOfContents`: Optional list of entries defining the hierarchical structure of the
 * legislative document. - `hasPart`: Optional list of legislative expression parts representing
 * components like articles or attachments that form a part of this document. - `encoding`: Optional
 * representations of this expression in multiple formats (e.g., HTML, XML).
 */
@Builder
@Schema(description = "A legislation expression and references to its manifestations.")
public record LegislationExpressionSchema(
    @JsonProperty("@context") @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String context,
    @JsonProperty("@id")
        @Schema(
            example = ApiConfig.Paths.LEGISLATION + "/eli/bund/bgbl-1/1975/s1760/1998-01-29/10/deu",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String id,
    @Nullable
        @Schema(
            example = "Kakaoerzeugnisse von 1. Dezember 2000 (BGBl. 1111)",
            description = "Vollzitat",
            nullable = true)
        String fullCitation,
    @Nullable
        @Schema(
            example = "[\"Zuletzt geändert durch Testanpassungen\"]",
            description = "Standangabe",
            nullable = true)
        List<String> standangabe,
    @Nullable
        @Schema(
            example = "[\"Hinweis Testdaten\"]",
            description = "Stand der dokumentarischen Bearbeitung",
            nullable = true)
        List<String> standDerDokumentarischenBearbeitung,
    @Schema(
            example = "Verordnung über Kakao und Kakaoerzeugnisse",
            description = "Amtliche Langüberschrift",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String name,
    @Schema(
            example = "KakaoV 2003",
            description = "Amtliche Buchstabenabkürzung, if it exists. Otherwise ris-abkuerzung.",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String abbreviation,
    @Schema(
            example = "StVO 2013",
            description = "The ris-abbreviation.",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String risAbbreviation,
    @Nullable
        @Schema(
            example = "Kakaoverordnung",
            description = "Amtliche Kurzüberschrift",
            nullable = true)
        String alternateName,
    @Schema(
            description = "The work the expression is based on",
            requiredMode = Schema.RequiredMode.REQUIRED)
        LegislationWorkSchema exampleOfWork,
    @Schema(
            example = "eli/bund/bgbl-1/1975/s1760/1998-01-29/10/deu",
            requiredMode = Schema.RequiredMode.REQUIRED)
        String legislationIdentifier,
    @Schema(
            description =
                """
                Textual string indicating a time period in [ISO 8601 time interval format](https://en.wikipedia.org/wiki/ISO_8601#Time_intervals)
                """,
            example = "1998-02-06/..",
            requiredMode = Schema.RequiredMode.REQUIRED,
            nullable = true)
        String temporalCoverage,
    @Schema(
            description = "Whether the legislation expression is currently in force.",
            requiredMode = Schema.RequiredMode.REQUIRED)
        LegalForceStatus legislationLegalForce,
    @Schema(
            description =
                "List of components (articles, preambles, conclusions, attachments, …) that form this legislation item.",
            requiredMode = Schema.RequiredMode.REQUIRED)
        List<LegislationExpressionPartSchema> hasPart,
    @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<LegislationObjectSchema> encoding)
    implements JsonldResource {

  @Override
  @Schema(example = JsonldTypes.LEGISLATION)
  public String getType() {
    return JsonldTypes.LEGISLATION;
  }
}
