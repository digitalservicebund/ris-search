import type {
  AdministrativeDirective,
  AnyDocument,
  CaseLawSearchSchema,
  DocumentEncodingSchema,
  LegislationExpression,
  LiteratureSearchSchema,
} from "~/types/api";

/**
 * Type guard asserting that the candidate is a caselaw document.
 *
 * @param candidate Document to check
 * @returns True if the document is a caselaw document.
 */
export function isCaselaw(candidate: AnyDocument): candidate is CaseLawSearchSchema {
  return candidate["@type"] === "Decision";
}

/**
 * Type guard asserting that the candidate is a legislation work document.
 *
 * @param candidate Document to check
 * @returns True if the document is a legislation work document.
 */
export function isLegislation(candidate: AnyDocument): candidate is LegislationExpression {
  return candidate["@type"] === "Legislation";
}

/**
 * Type guard asserting that the candidate is a literature document.
 *
 * @param candidate Document to check
 * @returns True if the document is a literature document.
 */
export function isLiterature(candidate: AnyDocument): candidate is LiteratureSearchSchema {
  return candidate["@type"] === "Literature";
}

/**
 * Type guard asserting that the candidate is an administrative directive document.
 *
 * @param candidate Document to check
 * @returns True if the document is an administrative directive document.
 */
export function isAdministrativeDirective(
  candidate: AnyDocument,
): candidate is AdministrativeDirective {
  return candidate["@type"] === "AdministrativeDirective";
}

/**
 * Returns the unique identifier of the document based on the type of the document.
 *
 * @param document Document to return the identifier for
 * @returns Identifier depending on the document type
 * @throws If the document is an unsupported type or the identifier is falsy
 */
export function getIdentifier(document: AnyDocument): string {
  let id = null;

  if (isCaselaw(document) || isLiterature(document) || isAdministrativeDirective(document)) {
    id = document.documentNumber;
  } else if (isLegislation(document)) {
    id = document.legislationIdentifier;
  }

  if (!id) throw new Error(`Failed to identify document with ID ${document["@id"]}`);

  return id;
}

export function getEncodingURL(
  encoding: DocumentEncodingSchema[] | null | undefined,
  format:
    | "text/html"
    | "application/xml"
    | "application/json"
    | "application/pdf"
    | "application/zip",
) {
  const specificEncoding = encoding?.find((e) => e.encodingFormat === format);
  return specificEncoding?.contentUrl;
}
