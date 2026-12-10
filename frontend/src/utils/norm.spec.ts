import dayjs from "dayjs";
import timezone from "dayjs/plugin/timezone";
import utc from "dayjs/plugin/utc";
import { without } from "lodash-es";
import { describe, expect, vi } from "vitest";
import type { LegislationExpression } from "~/types/api";
import {
  decodeEId,
  findNextFutureVersion,
  getEinzelnormEIdFromHref,
  getManifestationUrl,
  getMostRelevantExpression,
  getNormTitle,
  getValidityStatus,
  getVersionValidFrom,
  getVersionValidityStatus,
  isNormBodyEmpty,
  legislationArticlePath,
  rewriteNormLink,
  temporalCoverageToValidityInterval,
  type ValidityInterval,
} from "~/utils/norm";
import { parseDateGermanLocalTime } from "./dateFormatting";

dayjs.extend(utc);
dayjs.extend(timezone);

describe("temporalCoverageToValidityInterval", () => {
  it("returns undefined if temporal coverage is undefined", () => {
    const result = temporalCoverageToValidityInterval(undefined);
    expect(result).toBeUndefined();
  });

  it("extracts from and to date from full temporal coverage string", () => {
    const expectedFrom = parseDateGermanLocalTime("2025-09-01");
    const expectedTo = parseDateGermanLocalTime("2025-12-01");
    const result = temporalCoverageToValidityInterval("2025-09-01/2025-12-01");
    expect(result?.from).toStrictEqual(expectedFrom);
    expect(result?.to).toStrictEqual(expectedTo);
  });

  it("extracts from date from open end temporal coverage string", () => {
    const expectedFrom = parseDateGermanLocalTime("2025-09-01");
    const result = temporalCoverageToValidityInterval("2025-09-01/..");
    expect(result?.from).toStrictEqual(expectedFrom);
    expect(result?.to).toBeUndefined();
  });

  it("extracts to date from open start temporal coverage string", () => {
    const expectedTo = parseDateGermanLocalTime("2025-12-01");
    const result = temporalCoverageToValidityInterval("../2025-12-01");
    expect(result?.from).toBeUndefined();
    expect(result?.to).toStrictEqual(expectedTo);
  });

  it("extracts validity interval from open start and open end temporal coverage string", () => {
    const result = temporalCoverageToValidityInterval("../..");
    expect(result?.from).toBeUndefined();
    expect(result?.to).toBeUndefined();
  });
});

function setCurrentDate(dateTimeString: string) {
  const currentDate = dayjs.tz(dateTimeString, "YYYY-MM-DD HH:mm", "Europe/Berlin").toDate();
  vi.setSystemTime(currentDate);
}

function createInterval(from?: string, to?: string): ValidityInterval {
  return {
    from: from ? parseDateGermanLocalTime(from) : undefined,
    to: to ? parseDateGermanLocalTime(to) : undefined,
  };
}

describe("getValidityStatus", () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  for (const currentDate of ["2025-01-01 00:00", "2025-01-03 00:00", "2025-01-05 00:00"]) {
    it(`returns InForce for current date ${currentDate} and interval 2025-01-01-2025-01-05`, () => {
      setCurrentDate(currentDate);
      const result = getValidityStatus(createInterval("2025-01-01", "2025-01-05"));
      expect(result).toBe("InForce");
    });
  }

  it("returns future if start date is after current date", () => {
    setCurrentDate("2024-12-31 23:59");
    const result = getValidityStatus(createInterval("2025-01-01"));
    expect(result).toBe("FutureInForce");
  });

  it("returns historical if end date is before current date", () => {
    setCurrentDate("2025-01-01 00:00");
    const result = getValidityStatus(createInterval(undefined, "2024-12-31"));
    expect(result).toBe("Expired");
  });

  it("returns undefined if start and end date are undefined", () => {
    const result = getValidityStatus();
    expect(result).toBeUndefined();
  });
});

describe("getVersionValidFrom", () => {
  it("returns the start of the temporal coverage", () => {
    const validFrom = getVersionValidFrom({
      temporalCoverage: "2020-01-01/2021-01-01",
    });
    expect(validFrom?.format("YYYY-MM-DD")).toBe("2020-01-01");
  });

  it("returns undefined without temporal coverage", () => {
    expect(getVersionValidFrom({})).toBeUndefined();
  });
});

describe("getVersionValidityStatus", () => {
  beforeAll(() => {
    vi.useFakeTimers();
    vi.setSystemTime("2000-01-01");
  });

  afterAll(() => vi.useRealTimers());

  it.each([
    { temporalCoverage: "1990-01-01/1995-01-01", expected: "Expired" },
    { temporalCoverage: "1990-01-01/..", expected: "InForce" },
    { temporalCoverage: "2010-01-01/..", expected: "FutureInForce" },
    { temporalCoverage: undefined, expected: undefined },
  ])("returns $expected for $temporalCoverage", ({ temporalCoverage, expected }) => {
    expect(getVersionValidityStatus({ temporalCoverage })).toBe(expected);
  });
});

describe("findNextFutureVersion", () => {
  beforeAll(() => {
    vi.useFakeTimers();
    vi.setSystemTime("2000-01-01");
  });

  afterAll(() => vi.useRealTimers());

  it("returns the future version that comes into force first", () => {
    const versions = [
      { id: "current", temporalCoverage: "1990-01-01/.." },
      { id: "farFuture", temporalCoverage: "2020-01-01/.." },
      { id: "nextFuture", temporalCoverage: "2010-01-01/2019-12-31" },
      { id: "expired", temporalCoverage: "1980-01-01/1989-12-31" },
    ];
    expect(findNextFutureVersion(versions)?.id).toBe("nextFuture");
  });

  it("returns undefined if there is no future version", () => {
    const versions = [{ temporalCoverage: "1990-01-01/.." }];
    expect(findNextFutureVersion(versions)).toBeUndefined();
  });
});

describe("getManifestationUrl", () => {
  type EncodingExpression = Pick<LegislationExpression, "encoding">;

  it("returns undefined if metadata is undefined", () => {
    expect(getManifestationUrl(undefined, "application/xml")).toBeUndefined();
  });

  it("returns undefined if no encoding matches the format", () => {
    const metadata: EncodingExpression = {
      encoding: [
        {
          "@id": "",
          contentUrl: "html-url",
          encodingFormat: "text/html",
          inLanguage: "de",
        },
      ],
    };

    expect(
      getManifestationUrl(metadata as LegislationExpression, "application/xml"),
    ).toBeUndefined();
  });

  it("returns the contentUrl of the matching encoding", () => {
    const metadata: EncodingExpression = {
      encoding: [
        {
          "@id": "",
          contentUrl: "html-url",
          encodingFormat: "text/html",
          inLanguage: "de",
        },
        {
          "@id": "",
          contentUrl: "xml-url",
          encodingFormat: "application/xml",
          inLanguage: "de",
        },
      ],
    };

    expect(getManifestationUrl(metadata as LegislationExpression, "application/xml")).toBe(
      "xml-url",
    );
  });
});

type PartialExpression = Pick<
  LegislationExpression,
  "legislationLegalForce" | "temporalCoverage" | "legislationIdentifier"
>;

const currentExpression: PartialExpression = {
  legislationLegalForce: "InForce",
  temporalCoverage: "1999-01-01/..",
  legislationIdentifier: "currentExpression",
};

const secondCurrentExpression: PartialExpression = {
  legislationLegalForce: "InForce",
  temporalCoverage: "1999-06-01/..",
  legislationIdentifier: "secondCurrentExpression",
};

const veryOldExpression: PartialExpression = {
  legislationLegalForce: "NotInForce",
  temporalCoverage: "1871-05-15/1871-05-17",
  legislationIdentifier: "veryOldExpression",
};

const oldExpression: PartialExpression = {
  legislationLegalForce: "NotInForce",
  temporalCoverage: "1900-01-01/1980-01-01",
  legislationIdentifier: "oldExpression",
};

const upcomingExpression: PartialExpression = {
  legislationLegalForce: "NotInForce",
  temporalCoverage: "2001-01-01/..",
  legislationIdentifier: "upcomingExpression",
};

const farFutureExpression: PartialExpression = {
  legislationLegalForce: "NotInForce",
  temporalCoverage: "3000-01-01/..",
  legislationIdentifier: "farFutureExpression",
};

function transform(partialExpressions: PartialExpression[]): LegislationExpression[] {
  return partialExpressions.map((partialExpression) => partialExpression as LegislationExpression);
}

describe("getNormTitle", () => {
  type TitleExpression = Pick<LegislationExpression, "name" | "alternateName" | "abbreviation">;

  it("uses name if present", () => {
    const norm: TitleExpression = {
      name: "Gesetz über Foo und Bar",
      alternateName: "Foo Bar Gesetz",
      abbreviation: "FooBar",
    };

    expect(getNormTitle(norm as LegislationExpression)).toBe("Gesetz über Foo und Bar");
  });

  it("falls back to alternateName if name is empty", () => {
    const norm: TitleExpression = {
      name: "",
      alternateName: "Foo Bar Gesetz",
      abbreviation: "FooBar",
    };

    expect(getNormTitle(norm as LegislationExpression)).toBe("Foo Bar Gesetz");
  });

  it("falls back to abbreviation if name and alternateName are absent", () => {
    const norm: TitleExpression = {
      name: "",
      alternateName: undefined,
      abbreviation: "FooBar",
    };

    expect(getNormTitle(norm as LegislationExpression)).toBe("FooBar");
  });
});

describe("getMostRelevantExpression", () => {
  beforeAll(() => {
    vi.useFakeTimers();
    vi.setSystemTime("2000-01-01");
  });

  afterAll(() => vi.useRealTimers());

  const allExpressions = [
    veryOldExpression,
    oldExpression,
    currentExpression,
    upcomingExpression,
    farFutureExpression,
  ];

  it("picks a current expression if available", () => {
    const testCase = transform(allExpressions);
    expect(getMostRelevantExpression(testCase)).toBe("currentExpression");
  });

  it("picks the nearest future expression if there is no current expression", () => {
    const testCase = transform(without(allExpressions, currentExpression));
    expect(getMostRelevantExpression(testCase)).toBe("upcomingExpression");
  });

  it("picks the most recent past expression if there is no current or future expression", () => {
    const testCase = transform([veryOldExpression, oldExpression]);
    expect(getMostRelevantExpression(testCase)).toBe("oldExpression");
  });

  it("picks the first active expression if there is more than one", () => {
    const testCase = transform([currentExpression, secondCurrentExpression]);

    expect(getMostRelevantExpression(testCase)).toBe("currentExpression");
  });

  it("returns null if there are no expressions", () => {
    expect(getMostRelevantExpression([])).toBeNull();
  });

  it("treats an expression without temporal coverage as a past expression", () => {
    const expressionWithoutCoverage: PartialExpression = {
      legislationLegalForce: "NotInForce",
      temporalCoverage: null,
      legislationIdentifier: "expressionWithoutCoverage",
    };

    expect(
      getMostRelevantExpression(transform([expressionWithoutCoverage, upcomingExpression])),
    ).toBe("upcomingExpression");
    expect(getMostRelevantExpression(transform([expressionWithoutCoverage]))).toBe(
      "expressionWithoutCoverage",
    );
  });
});

describe("getNormMetadataItems", () => {
  it("creates correct labels", () => {
    const result = getNormMetadataItems({
      abbreviation: "",
      temporalCoverage: "",
    });

    expect(result.map((item) => item.label)).toEqual([
      "Abkürzung",
      "Status",
      "Gültig ab",
      "Gültig bis",
    ]);
  });

  it("converts invalid temporalCoverage to undefined/empty values", () => {
    const result = getNormMetadataItems({
      abbreviation: "",
      temporalCoverage: "",
    });

    expect(result[1]).toMatchObject({ type: "badge", values: [] });
    expect(result[2]).toMatchObject({ type: "text", value: undefined });
    expect(result[3]).toMatchObject({ type: "text", value: undefined });
  });

  it("converts properties to correct values", () => {
    const result = getNormMetadataItems({
      abbreviation: "ABC",
      temporalCoverage: "2025-05-06/2037-03-31",
    });

    expect(result[0]).toMatchObject({ type: "text", value: "ABC" });
    expect(result[2]).toMatchObject({ type: "text", value: "06.05.2025" });
    expect(result[3]).toMatchObject({ type: "text", value: "31.03.2037" });
  });

  it.each([
    ["1900-01-01/1950-01-01", "Außer Kraft", "red"],
    ["2025-05-06/2037-03-31", "Aktuell gültig", "green"],
    ["2070-01-01/..", "Zukünftig in Kraft", "yellow"],
  ])(
    "displays validity status as badge with color %s and label %s",
    (temporalCoverage, expectedLabel, expectedColor) => {
      const result = getNormMetadataItems({
        abbreviation: "ABC",
        temporalCoverage: temporalCoverage,
      });

      expect(result[1]).toMatchObject({
        type: "badge",
        values: [expectedLabel],
        color: expectedColor,
      });
    },
  );
});

describe("isNormBodyEmpty", () => {
  it("returns true if no document is given", () => {
    expect(isNormBodyEmpty(undefined)).toBe(true);
  });

  it.each([
    { description: "has no akn-body div", html: "<div></div>", expected: true },
    {
      description: "has an empty akn-body div",
      html: '<div class="akn-body"></div>',
      expected: true,
    },
    {
      description: "has an akn-body div containing only whitespace",
      html: '<div class="akn-body">   </div>',
      expected: true,
    },
    {
      description: "has an akn-body div with content",
      html: '<div class="akn-body"><p>Content</p></div>',
      expected: false,
    },
  ])("returns $expected if the document $description", ({ html, expected }) => {
    const doc = new DOMParser().parseFromString(html, "text/html");
    expect(isNormBodyEmpty(doc)).toBe(expected);
  });
});

describe("getEinzelnormEIdFromHref", () => {
  it("extracts the bare eId from an einzelnorm link", () => {
    expect(getEinzelnormEIdFromHref("regelungstext-1/art-z1.html")).toBe("art-z1");
  });

  it("extracts hierarchical eIds", () => {
    expect(getEinzelnormEIdFromHref("regelungstext-1/hauptteil-n1_abschnitt-n1_art-z1.html")).toBe(
      "hauptteil-n1_abschnitt-n1_art-z1",
    );
  });

  it("keeps the eId segment percent-encoded as emitted by the backend", () => {
    expect(getEinzelnormEIdFromHref("regelungstext-1/pr%C3%A4ambel-n1_formel-n1.html")).toBe(
      "pr%C3%A4ambel-n1_formel-n1",
    );
  });

  it("returns null for hash-only links", () => {
    expect(getEinzelnormEIdFromHref("#footnote-1")).toBeNull();
  });

  it("returns null for absolute links", () => {
    expect(getEinzelnormEIdFromHref("https://example.com/foo.html")).toBeNull();
    expect(getEinzelnormEIdFromHref("/gesetze/eli/foo.html")).toBeNull();
  });

  it("returns null for relative links without the .html suffix", () => {
    expect(getEinzelnormEIdFromHref("regelungstext-1/art-z1")).toBeNull();
  });

  it("returns null for links with a query or hash", () => {
    expect(getEinzelnormEIdFromHref("regelungstext-1/art-z1.html?foo=bar")).toBeNull();
    expect(getEinzelnormEIdFromHref("regelungstext-1/art-z1.html#frag")).toBeNull();
  });
});

describe("decodeEId", () => {
  it("keeps an unencoded eId as it is", () => {
    expect(decodeEId("art-z§§ 1 bis 3")).toBe("art-z§§ 1 bis 3");
  });

  it("decodes an already encoded eId", () => {
    expect(decodeEId("art-z%C2%A7%C2%A7%201%20bis%203")).toBe("art-z§§ 1 bis 3");
  });

  it("keeps an eId that is not validly encoded as it is", () => {
    expect(decodeEId("art-z50%")).toBe("art-z50%");
  });
});

describe("legislationArticlePath", () => {
  it("returns the legislation path without an eId", () => {
    expect(legislationArticlePath("eli/bund/2020")).toBe("/gesetze/eli/bund/2020");
  });

  it("appends the decoded eId, so the router doesn't encode it twice", () => {
    expect(legislationArticlePath("eli/bund/2020", "art-z%C2%A7%C2%A7%201%20bis%203")).toBe(
      "/gesetze/eli/bund/2020/art-z§§ 1 bis 3",
    );
  });
});

describe("rewriteNormLink", () => {
  const path = "/gesetze/eli/bund/bgbl-1/2000/s1016/2023-04-26/10/deu";
  const url = new URL(`https://portal.example${path}?from=search`);

  it.each<[string, string | null, string | undefined, string | null]>([
    ["removes a link without an href", null, "search", null],
    ["removes a link with an empty href", "", "search", null],
    ["keeps a link to an anchor on the same page", "#fn-1", "search", "#fn-1"],
    [
      "points an article link to the single article page",
      "regelungstext-1/art-z1.html",
      "search",
      `${path}/art-z1?from=search`,
    ],
    [
      "points an article link to the single article page without a source",
      "regelungstext-1/art-z1.html",
      undefined,
      `${path}/art-z1`,
    ],
    [
      "adds the source to absolute links on the same site",
      "https://portal.example/gesetze/foo",
      "search",
      "/gesetze/foo?from=search",
    ],
    [
      "adds the source to relative links on the same site",
      "/gesetze/foo",
      "search",
      "/gesetze/foo?from=search",
    ],
    [
      "keeps the existing query and anchor of a link on the same site",
      "/gesetze/foo?bar=1#baz",
      "search",
      "/gesetze/foo?bar=1&from=search#baz",
    ],
    [
      "keeps links on the same site as they are without a source",
      "/gesetze/foo?bar=1#baz",
      undefined,
      "/gesetze/foo?bar=1#baz",
    ],
    [
      "keeps links to other sites as they are",
      "https://example.com/foo?bar=1",
      "search",
      "https://example.com/foo?bar=1",
    ],
  ])("%s", (_, href, from, expected) => {
    expect(rewriteNormLink(href, { path, url, from })).toBe(expected);
  });
});
