import { describe, expect } from "vitest";
import { getLiteratureDetailItems, getLiteratureMetadataItems } from "./literature";

const getTitleDataTestData = [
  ["headline1", undefined, undefined, "headline1"],
  ["headline1", undefined, "headline3", "headline1"],
  ["headline1", "headline2", undefined, "headline1"],
  ["headline1", "headline2", "headline3", "headline1"],
  [undefined, "headline2", undefined, "headline2"],
  [undefined, undefined, "headline3", "headline3"],
  [undefined, undefined, undefined, undefined],
  [undefined, "headline2", "headline3", "headline2"],
];

const zipDownloadLink = {
  label: "Download:",
  text: "Diesen Literaturnachweis als ZIP herunterladen",
  type: "link",
  url: undefined,
};

describe("getTitle", () => {
  it("returns undefined if literature is undefined", () => {
    expect(getTitle()).toBeUndefined();
  });

  it.each(getTitleDataTestData)(
    "given headlines: '%s', '%s', '%s' returns title '%s'",
    (headline, alternativeHeadline, headlineAdditions, expectedTitle) => {
      const result = getTitle({
        haupttitel: headline,
        dokumentarischerTitel: alternativeHeadline,
        haupttitelzusatz: headlineAdditions,
      });

      expect(result).toEqual(expectedTitle);
    },
  );
});

describe("getLiteratureMetadataItems", () => {
  it("creates correct labels", () => {
    const result = getLiteratureMetadataItems();

    expect(result.map((item) => item.label)).toEqual([
      "Dokumenttyp",
      "Fundstelle",
      "Autor",
      "Veröffentlichungsjahr",
    ]);
  });

  it("converts empty properties to undefined values", () => {
    const result = getLiteratureMetadataItems({
      dokumenttypen: [],
      fundstellenUnselbstaendig: [],
      verfasser: [],
      veroeffentlichungsJahre: [],
    });

    expect(result[0]).toMatchObject({ type: "text", value: undefined });
    expect(result[1]).toMatchObject({ type: "badge", values: [] });
    expect(result[2]).toMatchObject({ type: "text", value: undefined });
    expect(result[3]).toMatchObject({ type: "text", value: undefined });
  });

  it("converts properties with one value", () => {
    const result = getLiteratureMetadataItems({
      dokumenttypen: ["Foo"],
      fundstellenUnselbstaendig: ["Ref"],
      verfasser: ["Mustermann, Max"],
      veroeffentlichungsJahre: ["2015"],
    });

    expect(result[0]).toMatchObject({ type: "text", value: "Foo" });
    expect(result[1]).toMatchObject({ type: "badge", values: ["Ref"] });
    expect(result[2]).toMatchObject({ type: "text", value: "Max Mustermann" });
    expect(result[3]).toMatchObject({ type: "text", value: "2015" });
  });

  it("converts properties with multiple values", () => {
    const result = getLiteratureMetadataItems({
      dokumenttypen: ["Foo", "Bar"],
      fundstellenUnselbstaendig: ["Ref1", "Ref2"],
      verfasser: ["Mustermann, Max", "Musterfrau, Sabine"],
      veroeffentlichungsJahre: ["2015", "2016"],
    });

    expect(result[0]).toMatchObject({ type: "text", value: "Foo, Bar" });
    expect(result[1]).toMatchObject({
      type: "badge",
      values: ["Ref1", "Ref2"],
    });
    expect(result[2]).toMatchObject({
      type: "text",
      value: "Max Mustermann, Sabine Musterfrau",
    });
    expect(result[3]).toMatchObject({ type: "text", value: "2015, 2016" });
  });

  it("concatenates dependent and independent references if they exist", () => {
    const result = getLiteratureMetadataItems({
      fundstellenUnselbstaendig: ["Dep Ref"],
      fundstellenSelbstaendig: ["Indep Ref"],
    });

    expect(result[1]).toMatchObject({
      type: "badge",
      values: ["Dep Ref", "Indep Ref"],
    });
  });
});

describe("getLiteratureDetailsItems", () => {
  it.each([
    [undefined, [], "Norm:"],
    [[], [], "Norm:"],
    [["Ref 1"], ["Ref 1"], "Norm:"],
    [["Ref 1", "Ref 2"], ["Ref 1", "Ref 2"], "Normen:"],
  ])(
    "given norm references '%o' creates item with value '%s' labeled '%s'",
    (normReferences, expectedValue, expectedLabel) => {
      const result = getLiteratureDetailItems({
        referenzenNorm: normReferences,
      });
      expect(result[0]).toEqual({
        type: "badge",
        label: expectedLabel,
        values: expectedValue,
      });
    },
  );

  it.each([
    [undefined, undefined],
    [[], undefined],
    [["Mustermann, Max"], "Max Mustermann"],
    [["Mustermann, Max", "Musterfrau, Sabine"], "Max Mustermann, Sabine Musterfrau"],
  ])(
    "given collaborators '%o' creates \"Mitarbeiter\" item with value '%s'",
    (collaborators, expectedValue) => {
      const result = getLiteratureDetailItems({
        mitarbeiter: collaborators,
      });
      expect(result[1]).toEqual({
        type: "text",
        label: "Mitarbeiter:",
        value: expectedValue,
      });
    },
  );

  it.each([
    [undefined, undefined],
    [[], undefined],
    [["Mustermann, Max"], "Max Mustermann"],
    [["Mustermann, Max", "Musterfrau, Sabine"], "Max Mustermann, Sabine Musterfrau"],
  ])(
    "given originators '%o' creates \"Urheber\" item with value '%s'",
    (originators, expectedValue) => {
      const result = getLiteratureDetailItems({
        urheber: originators,
      });
      expect(result[2]).toEqual({
        type: "text",
        label: "Urheber:",
        value: expectedValue,
      });
    },
  );

  it.each([
    [undefined, undefined, "Kongress:"],
    [[], undefined, "Kongress:"],
    [["Note 1"], "Note 1", "Kongress:"],
    [["Note 1", "Note 2"], "Note 1, Note 2", "Kongresse:"],
  ])(
    "given conferenceNotes '%o' creates item with value '%s' labeled '%s'",
    (conferenceNotes, expectedValue, expectedLabel) => {
      const result = getLiteratureDetailItems({
        kongressvermerke: conferenceNotes,
      });
      expect(result[3]).toEqual({
        type: "text",
        label: expectedLabel,
        value: expectedValue,
      });
    },
  );

  it("returns sli details for sli documents with singular properties", () => {
    const result = getLiteratureDetailItems({
      dokumentnummer: "LIT-123",
      referenzenNorm: ["GG, Art 6 Abs 2 S 1, 1949-05-23"],
      mitarbeiter: ["Doe, John", "Doe, Jane"],
      begruender: ["Doe, Founder"],
      bearbeiter: ["Doe, Editor"],
      urheber: ["FOO"],
      herausgeberPersonen: ["Doe, Publisher"],
      herausgeberInstitutionen: ["Institution"],
      verlagsangaben: ["Nomos, Baden-Baden"],
      ausgabe: "first edition",
      teilbaende: ["Teilband 1"],
      kongressvermerke: ["Internationaler Kongress 2025, Berlin, GER"],
      hochschulschriftenvermerke: ["University"],
      literaturtyp: "sli",
      bestellnummern: ["ISBN-XXXX"],
      encoding: [
        {
          "@id": "id",
          inLanguage: "de",
          "@type": "MediaObject",
          encodingFormat: "application/zip",
          contentUrl: "content.zip",
        },
      ],
    });

    expect(new Set(result)).toEqual(
      new Set([
        {
          type: "badge",
          label: "Norm:",
          values: ["GG, Art 6 Abs 2 S 1, 1949-05-23"],
        },
        { type: "text", label: "Bearbeiter:", value: "Editor Doe" },
        { type: "text", label: "Mitarbeiter:", value: "John Doe, Jane Doe" },
        { type: "text", label: "Urheber:", value: "FOO" },
        { type: "text", label: "Begründer:", value: "Founder Doe" },
        {
          type: "text",
          label: "Herausgeber:",
          value: "Institution, Publisher Doe",
        },
        { type: "text", label: "Verlag:", value: "Nomos, Baden-Baden" },
        { type: "text", label: "Ausgabe:", value: "first edition" },
        { type: "text", label: "Bestellnummer:", value: "ISBN-XXXX" },
        { type: "list", label: "Teilband:", values: ["Teilband 1"] },
        {
          type: "text",
          label: "Kongress:",
          value: "Internationaler Kongress 2025, Berlin, GER",
        },
        { type: "text", label: "Hochschule:", value: "University" },
        { ...zipDownloadLink, url: "content.zip" },
      ]),
    );
  });

  it("returns sli details for sli documents and transforms plural properties", () => {
    const result = getLiteratureDetailItems({
      dokumentnummer: "LIT-123",
      referenzenNorm: ["GG, Art 6 Abs 2 S 1, 1949-05-23", "GG, Art 4 Abs 3 S 1, 1949-05-23"],
      mitarbeiter: ["Doe, John", "Doe, Jane"],
      begruender: ["Doe, Founder"],
      bearbeiter: ["Doe, Editor"],
      urheber: ["FOO"],
      herausgeberPersonen: ["Doe, Publisher"],
      herausgeberInstitutionen: ["Institution"],
      verlagsangaben: ["Nomos, Baden-Baden"],
      ausgabe: "first edition",
      teilbaende: ["Teilband 1", "Teilband 2"],
      kongressvermerke: ["Internationaler Kongress 2025, Berlin, GER", "Kongress 2"],
      hochschulschriftenvermerke: ["University 1", "University 2"],
      literaturtyp: "sli",
      bestellnummern: ["ISBN-XXXX"],
    });

    expect(new Set(result)).toEqual(
      new Set([
        {
          type: "badge",
          label: "Normen:",
          values: ["GG, Art 6 Abs 2 S 1, 1949-05-23", "GG, Art 4 Abs 3 S 1, 1949-05-23"],
        },
        { type: "text", label: "Bearbeiter:", value: "Editor Doe" },
        { type: "text", label: "Mitarbeiter:", value: "John Doe, Jane Doe" },
        { type: "text", label: "Urheber:", value: "FOO" },
        { type: "text", label: "Begründer:", value: "Founder Doe" },
        {
          type: "text",
          label: "Herausgeber:",
          value: "Institution, Publisher Doe",
        },
        { type: "text", label: "Verlag:", value: "Nomos, Baden-Baden" },
        { type: "text", label: "Ausgabe:", value: "first edition" },
        { type: "text", label: "Bestellnummer:", value: "ISBN-XXXX" },
        {
          type: "list",
          label: "Teilband:",
          values: ["Teilband 1", "Teilband 2"],
        },
        {
          type: "text",
          label: "Kongresse:",
          value: "Internationaler Kongress 2025, Berlin, GER, Kongress 2",
        },
        {
          type: "text",
          label: "Hochschulen:",
          value: "University 1, University 2",
        },
        zipDownloadLink,
      ]),
    );
  });

  it("handles empty values in sli details", () => {
    const result = getLiteratureDetailItems({
      literaturtyp: "sli",
    });

    expect(new Set(result)).toEqual(
      new Set([
        { type: "badge", label: "Norm:", values: [] },
        { type: "text", label: "Bearbeiter:", value: undefined },
        { type: "text", label: "Mitarbeiter:", value: undefined },
        { type: "text", label: "Urheber:", value: undefined },
        { type: "text", label: "Begründer:", value: undefined },
        { type: "text", label: "Herausgeber:", value: undefined },
        { type: "text", label: "Verlag:", value: undefined },
        { type: "text", label: "Ausgabe:", value: undefined },
        { type: "text", label: "Bestellnummer:", value: undefined },
        { type: "list", label: "Teilband:", values: [] },
        { type: "text", label: "Kongress:", value: undefined },
        { type: "text", label: "Hochschule:", value: undefined },
        zipDownloadLink,
      ]),
    );
  });

  it("merges publishers and publisherOrganizations", () => {
    const result = getLiteratureDetailItems({
      literaturtyp: "sli",
      herausgeberPersonen: ["Doe, Publisher1", "Doe, Publisher2"],
      herausgeberInstitutionen: ["Institution1", "Institution2"],
    });

    const herausgeberItem = result.find((item) => item.label === "Herausgeber:");
    expect(herausgeberItem).toMatchObject({
      value: "Institution1, Institution2, Publisher1 Doe, Publisher2 Doe",
    });
  });

  it("handles only publishers when publisherOrganizations is empty", () => {
    const result = getLiteratureDetailItems({
      literaturtyp: "sli",
      herausgeberPersonen: ["Doe, Publisher"],
      herausgeberInstitutionen: [],
    });

    const herausgeberItem = result.find((item) => item.label === "Herausgeber:");
    expect(herausgeberItem).toMatchObject({ value: "Publisher Doe" });
  });

  it("handles only publisherOrganizations when publishers is empty", () => {
    const result = getLiteratureDetailItems({
      literaturtyp: "sli",
      herausgeberPersonen: [],
      herausgeberInstitutionen: ["Institution"],
    });

    const herausgeberItem = result.find((item) => item.label === "Herausgeber:");
    expect(herausgeberItem).toMatchObject({ value: "Institution" });
  });
});
