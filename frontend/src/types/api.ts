import type { components, operations } from "./api-generated.d.ts";
export type { components, operations } from "./api-generated.d.ts";

// Shared
export type LegalForceStatus = NonNullable<
  components["schemas"]["LegislationExpressionSchema"]["legislationLegalForce"]
>;

export type TextMatch = components["schemas"]["TextMatchSchema"];

export interface SearchResult<T> {
  item: T;
  textMatches: TextMatch[];
}

export interface JSONLDList<T> {
  "@type"?: string;
  "@id"?: string;
  totalItems?: number;
  member?: T[];
  view?: components["schemas"]["PartialCollectionViewSchema"];
}

// Statistics
export type Statistics = components["schemas"]["StatisticsApiSchema"];

// Case law
export type Rechtsprechung = components["schemas"]["RechtsprechungSchema"];
export type CaseLawSearchSchema = components["schemas"]["CaseLawSearchSchema"];
export type VorgehendeEntscheidung = components["schemas"]["VorgehendeEntscheidungSchema"];
export type NachgehendeEntscheidung = components["schemas"]["NachgehendeEntscheidungSchema"];
export type ZitierungRechtsprechung = components["schemas"]["ZitierungRechtsprechungSchema"];
export type ZitierungLiteraturSelbststaendig =
  components["schemas"]["ZitierungLiteraturSelbststaendigSchema"];
export type ZitierungLiteraturUnselbststaendig =
  components["schemas"]["ZitierungLiteraturUnselbststaendigSchema"];

// Legislation
export type LegislationWork = components["schemas"]["LegislationWorkSchema"];
export type PublicationSchema = components["schemas"]["PublicationIssueSchema"];

export type LegislationManifestation = components["schemas"]["LegislationObjectSchema"];

export type LegislationExpression = components["schemas"]["LegislationExpressionSchema"];

export type LegislationExpressionPartSchema =
  components["schemas"]["LegislationExpressionPartSchema"];

export type Article = components["schemas"]["LegislationExpressionPartSchema"];

export type ArtikelFassung = components["schemas"]["ArticleVersionSchema"];

// Literature
export type Literaturnachweis = components["schemas"]["LiteraturnachweisSchema"];
export type LiteratureSearchSchema = components["schemas"]["LiteratureSearchSchema"];

// Administrative directives
export type AdministrativeDirective = components["schemas"]["AdministrativeDirectiveSchema"];
export type AdministrativeDirectiveSearchSchema =
  components["schemas"]["AdministrativeDirectiveSearchSchema"];

export type DocumentEncodingSchema = components["schemas"]["DocumentEncodingSchema"];

// Search / court
export type CourtSearchResult = components["schemas"]["CourtSearchResult"];

// Query parameter types for API endpoints
type QueryParams<T extends keyof operations> = NonNullable<operations[T]["parameters"]["query"]>;

export type DocumentSearchParams = QueryParams<"searchAllDocuments">;
export type LuceneSearchParams = QueryParams<"search">;
export type LegislationSearchParams = QueryParams<"searchAndFilterLegislation">;
export type CourtsSearchParams = QueryParams<"getRechtsprechungCourts">;

// Frontend-only types
export type AnyDocument =
  | CaseLawSearchSchema
  | LegislationExpression
  | LiteratureSearchSchema
  | AdministrativeDirective;

export enum DocumentKind {
  /** Rechtsprechung */
  CaseLaw = "R",
  /** Rechtsnorm: Gesetze, Satzungen und Rechtsverordnungen */
  Norm = "N",
  /** Literatur */
  Literature = "L",
  /** Verwaltungsvorschriften */
  AdministrativeDirective = "V",

  All = "A",
}
