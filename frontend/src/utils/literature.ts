import type { DetailsListItem } from "~/components/documents/DetailsList.vue";
import type { MetadataItem } from "~/components/documents/Metadata.vue";
import type { Literaturnachweis } from "~/types/api";

export function getTitle(literature?: Partial<Literaturnachweis>) {
  return [
    literature?.haupttitel,
    literature?.dokumentarischerTitel,
    literature?.haupttitelzusatz,
  ].find((title) => title !== null && title !== undefined);
}

export function getLiteratureMetadataItems(
  literature?: Partial<Literaturnachweis>,
): MetadataItem[] {
  const references = [
    ...(literature?.fundstellenUnselbstaendig ?? []),
    ...(literature?.fundstellenSelbstaendig ?? []),
  ];
  return [
    {
      type: "text",
      label: "Dokumenttyp",
      value: formatArray(literature?.dokumenttypen ?? []),
    },
    {
      type: "badge",
      label: "Fundstelle",
      values: references,
      color: "gray",
    },
    {
      type: "text",
      label: "Autor",
      value: formatArray(formatNames(literature?.verfasser ?? [])),
    },
    {
      type: "text",
      label: "Veröffentlichungsjahr",
      value: formatArray(literature?.veroeffentlichungsJahre ?? []),
    },
  ];
}

export function getLiteratureDetailItems(
  literature?: Partial<Literaturnachweis>,
): DetailsListItem[] {
  if (literature?.literaturtyp == "sli") {
    return getSliLiteratureDetailItems(literature);
  }
  return getUliLiteratureDetailItems(literature);
}

export function getUliLiteratureDetailItems(
  literature?: Partial<Literaturnachweis>,
): DetailsListItem[] {
  const normReferences = literature?.referenzenNorm ?? [];
  const conferenceNotes = literature?.kongressvermerke ?? [];
  return [
    {
      type: "badge",
      label: getSingularOrPlural("Norm:", "Normen:", normReferences.length),
      values: normReferences,
    },
    {
      type: "text",
      label: "Mitarbeiter:",
      value: formatArray(formatNames(literature?.mitarbeiter ?? [])),
    },
    {
      type: "text",
      label: "Urheber:",
      value: formatArray(formatNames(literature?.urheber ?? [])),
    },
    {
      type: "text",
      label: getSingularOrPlural("Kongress:", "Kongresse:", conferenceNotes.length),
      value: formatArray(conferenceNotes),
    },
    getDownloadDetailItem(literature),
  ];
}

export function getSliLiteratureDetailItems(
  literature?: Partial<Literaturnachweis>,
): DetailsListItem[] {
  const normReferences = literature?.referenzenNorm ?? [];
  const conferenceNotes = literature?.kongressvermerke ?? [];
  const universityNotes = literature?.hochschulschriftenvermerke ?? [];

  const publisherOrganizations = literature?.herausgeberInstitutionen ?? [];
  const formattedPublishers = formatNames(literature?.herausgeberPersonen ?? []);
  const mergedPublishers = [...publisherOrganizations, ...formattedPublishers];

  return [
    {
      type: "badge",
      label: getSingularOrPlural("Norm:", "Normen:", normReferences.length),
      values: normReferences,
    },
    {
      type: "text",
      label: "Bearbeiter:",
      value: formatArray(formatNames(literature?.bearbeiter ?? [])),
    },
    {
      type: "text",
      label: "Mitarbeiter:",
      value: formatArray(formatNames(literature?.mitarbeiter ?? [])),
    },
    {
      type: "text",
      label: "Urheber:",
      value: formatArray(formatNames(literature?.urheber ?? [])),
    },
    {
      type: "text",
      label: "Begründer:",
      value: formatArray(formatNames(literature?.begruender ?? [])),
    },
    {
      type: "text",
      label: "Herausgeber:",
      value: formatArray(mergedPublishers),
    },
    {
      type: "text",
      label: "Verlag:",
      value: formatArray(literature?.verlagsangaben ?? []),
    },
    {
      type: "text",
      label: "Ausgabe:",
      value: literature?.ausgabe ?? undefined,
    },
    {
      type: "text",
      label: "Bestellnummer:",
      value: formatArray(literature?.bestellnummern ?? []),
    },
    {
      type: "list",
      label: "Teilband:",
      values: literature?.teilbaende ?? [],
    },
    {
      type: "text",
      label: getSingularOrPlural("Kongress:", "Kongresse:", conferenceNotes.length),
      value: formatArray(conferenceNotes),
    },
    {
      type: "text",
      label: getSingularOrPlural("Hochschule:", "Hochschulen:", universityNotes.length),
      value: formatArray(universityNotes),
    },
    getDownloadDetailItem(literature),
  ];
}

function getDownloadDetailItem(literature?: Partial<Literaturnachweis>): DetailsListItem {
  return {
    type: "link",
    label: "Download:",
    url: getEncodingURL(literature?.encoding, "application/zip"),
    text: "Diesen Literaturnachweis als ZIP herunterladen",
  };
}
