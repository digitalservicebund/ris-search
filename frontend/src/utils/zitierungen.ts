import type {
  Literaturnachweis,
  Rechtsprechung,
  ZitierungLiteraturSelbststaendig,
  ZitierungLiteraturUnselbststaendig,
  ZitierungRechtsprechung,
} from "~/types/api";
import { dateFormattedLongGerman } from "~/utils/dateFormatting";
import { type DocumentLink, toDocumentLink } from "~/utils/documentLink";
import { isNotBlank, joinNonBlank } from "~/utils/textFormatting";

export type ZitierungenGroup = { heading: string; links: DocumentLink[] };

export type ZitierungenSection = { heading: string; groups: ZitierungenGroup[] };

type Zitierung = Pick<ZitierungRechtsprechung, "richtung" | "dokumentnummer">;

/**
 * Formats a cited court decision, e.g. "Parallelentscheidung BVerwG Leipzig, 27. August 2026 — 6 B
 * 13.26"
 */
export function formatZitierungRechtsprechung(
  zitierung: ZitierungRechtsprechung,
): string | undefined {
  const { artDerZitierung, gericht, entscheidungsdatum, aktenzeichen } = zitierung;

  const artUndGericht = joinNonBlank(
    [artDerZitierung, gericht?.gerichtstyp, gericht?.gerichtsort],
    " ",
  );
  const datum = dateFormattedLongGerman(entscheidungsdatum);
  const herkunft = joinNonBlank([artUndGericht, datum], ", ");

  return joinNonBlank([herkunft, aktenzeichen], " — ") || undefined;
}

/**
 * Formats a cited dependent publication (ULI), e.g. "Kugelmüller-Pugh, Anette; DStR (Deutsches
 * Steuerrecht) 2026, 1636"
 */
export function formatZitierungLiteraturUnselbststaendig(
  zitierung: ZitierungLiteraturUnselbststaendig,
): string | undefined {
  const { autor, fundstelle } = zitierung;

  const titel = fundstelle?.periodikum?.titel;
  const titelInKlammern = isNotBlank(titel) ? `(${titel})` : undefined;
  const fundstelleFormatted = joinNonBlank(
    [fundstelle?.periodikum?.abkuerzung, titelInKlammern, fundstelle?.zitatstelle],
    " ",
  );

  return joinNonBlank([autor, fundstelleFormatted], "; ") || undefined;
}

/**
 * Formats a cited independent publication (SLI), e.g. "Böhringer, Ayse-Martina; Pandemie im offenen
 * Grundrechtsstaat 2021"
 */
export function formatZitierungLiteraturSelbststaendig(
  zitierung: ZitierungLiteraturSelbststaendig,
): string | undefined {
  const { autor, titel, veroeffentlichungsjahr } = zitierung;

  const werk = joinNonBlank([titel, veroeffentlichungsjahr], " ");

  return joinNonBlank([autor, werk], "; ") || undefined;
}

function toLinks<T extends Zitierung>(
  zitierungen: T[],
  format: (zitierung: T) => string | undefined,
  basePath: string,
  from?: string,
): DocumentLink[] {
  return zitierungen.flatMap((zitierung) => {
    const text = format(zitierung);
    const link = toDocumentLink(text, basePath, zitierung.dokumentnummer, from);
    return link ?? [];
  });
}

function isAktiv(zitierung: Zitierung): boolean {
  return zitierung.richtung === "aktiv";
}

function isPassiv(zitierung: Zitierung): boolean {
  return zitierung.richtung === "passiv";
}

type ZitierungenSource = Pick<
  Rechtsprechung | Literaturnachweis,
  | "zitierungenRechtsprechung"
  | "zitierungenLiteraturSelbststaendig"
  | "zitierungenLiteraturUnselbststaendig"
>;

function rechtsprechungLinks(
  source: ZitierungenSource,
  filter: (zitierung: Zitierung) => boolean,
  from?: string,
): DocumentLink[] {
  return toLinks(
    (source.zitierungenRechtsprechung ?? []).filter(filter),
    formatZitierungRechtsprechung,
    "/gerichtsentscheidungen",
    from,
  );
}

function literaturLinks(
  source: ZitierungenSource,
  filter: (zitierung: Zitierung) => boolean,
  from?: string,
): DocumentLink[] {
  const selbststaendig = toLinks(
    (source.zitierungenLiteraturSelbststaendig ?? []).filter(filter),
    formatZitierungLiteraturSelbststaendig,
    "/literaturnachweise",
    from,
  );
  const unselbststaendig = toLinks(
    (source.zitierungenLiteraturUnselbststaendig ?? []).filter(filter),
    formatZitierungLiteraturUnselbststaendig,
    "/literaturnachweise",
    from,
  );
  return [...selbststaendig, ...unselbststaendig];
}

function withoutEmpty(sections: ZitierungenSection[]): ZitierungenSection[] | undefined {
  const nonEmpty = sections
    .map((section) => ({
      ...section,
      groups: section.groups.filter((group) => group.links.length > 0),
    }))
    .filter((section) => section.groups.length > 0);

  return nonEmpty.length > 0 ? nonEmpty : undefined;
}

/**
 * Collects the citations of a court decision that are shown in the Zitierungen tab.
 *
 * @returns The non-empty sections, or undefined if there is nothing to show
 */
export function getRechtsprechungZitierungen(
  rechtsprechung: Rechtsprechung,
  from?: string,
): ZitierungenSection[] | undefined {
  return withoutEmpty([
    {
      heading: "Diese Entscheidung wird zitiert in",
      groups: [
        {
          heading: "Gerichtsentscheidungen",
          links: rechtsprechungLinks(rechtsprechung, isPassiv, from),
        },
        { heading: "Literaturnachweise", links: literaturLinks(rechtsprechung, isPassiv, from) },
      ],
    },
    {
      heading: "Diese Entscheidung zitiert",
      groups: [
        {
          heading: "Gerichtsentscheidungen",
          links: rechtsprechungLinks(rechtsprechung, isAktiv, from),
        },
      ],
    },
  ]);
}

/**
 * Collects the citations of a Literaturnachweis that are shown in the Zitierungen tab.
 *
 * @returns The non-empty sections, or undefined if there is nothing to show
 */
export function getLiteraturnachweisZitierungen(
  literaturnachweis: Literaturnachweis,
  from?: string,
): ZitierungenSection[] | undefined {
  return withoutEmpty([
    {
      heading: "Dieses Dokument zitiert",
      groups: [
        {
          heading: "Gerichtsentscheidungen",
          links: rechtsprechungLinks(literaturnachweis, isAktiv, from),
        },
        {
          heading: "Literaturnachweise",
          links: literaturLinks(literaturnachweis, isAktiv, from),
        },
      ],
    },
  ]);
}
