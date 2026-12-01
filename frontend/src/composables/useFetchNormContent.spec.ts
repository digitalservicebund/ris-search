import type { FetchHook } from "ofetch";
import { describe, expect, it, vi } from "vitest";
import type {
  LegislationExpression,
  LegislationManifestation,
} from "~/types/api";
import {
  useFetchNormArticleContent,
  useFetchNormContent,
} from "./useFetchNormContent";

const { mockFetch } = vi.hoisted(() => {
  return {
    mockFetch: vi.fn(),
  };
});

vi.mock("~/plugins/risBackend", () => ({
  default: defineNuxtPlugin(() => ({ provide: { risBackend: mockFetch } })),
  extendOnRequest: (...cbs: FetchHook[]) => cbs,
}));

describe("useFetchNormContent", () => {
  const consoleInfoMock = vi
    .spyOn(console, "info")
    .mockImplementation(() => undefined);
  const consoleErrorMock = vi
    .spyOn(console, "error")
    .mockImplementation(() => undefined);

  afterAll(() => {
    consoleInfoMock.mockReset();
    consoleErrorMock.mockReset();
  });
  beforeEach(() => {
    mockFetch.mockReset();
    // Needed because useAsyncData caches its result for the same keys
    clearNuxtData();
  });

  const expressionEli = "test-eli";
  const mockMetadata = {
    encoding: [
      {
        "@id": "test-encoding-id",
        encodingFormat: "text/html",
        contentUrl: "/v1/test-content-url.html",
        "@type": "LegislationObject",
        inLanguage: "deu",
      },
    ],
    hasPart: [],
  } as Partial<LegislationExpression>;

  function mockHtml(body: string) {
    mockFetch.mockReturnValueOnce(mockMetadata);
    mockFetch.mockReturnValueOnce("<html><body>" + body + "</body></html>");
  }

  it("should fetch JSON and HTML data", async () => {
    const expectedHtml = `
    <section class="dokumentenkopf">
      <div class="fussnoten">Footnote content</div>
      <div class="titel">Title</div>
      <div class="akn-container"><p>Besonderer Hinweis</p></div>
      <ul class="nichtamtliche-fussnoten"><li>Notes</li></ul>
    </section>
   <div class="akn-body">Test HTML content</div>`;

    mockFetch.mockReturnValueOnce(mockMetadata);
    mockFetch.mockReturnValueOnce(
      "<html><body>" + expectedHtml + "</body></html>",
    );

    const { data } = await useFetchNormContent(expressionEli);
    expect(data.value?.legislation).toEqual(mockMetadata);
    expect(data.value?.html.parts).toEqual({
      inhaltsuebersicht: undefined,
      titel: `<div class="titel">Title</div>`,
      amtlicheFussnoten: `<div class="fussnoten">Footnote content</div>`,
      nichtamtlicheFussnoten: `<ul class="nichtamtliche-fussnoten"><li>Notes</li></ul>`,
      besondererHinweis: `<div class="akn-container"><p>Besonderer Hinweis</p></div>`,
    });
    expect(data.value?.html.text).toEqual({
      amtlicheFussnotenLength: 16,
    });
    expect(data.value?.html.body.trim()).toBe(
      `<div class="akn-body">Test HTML content</div>`,
    );
    expect(data.value?.html.isEmpty).toBe(false);

    expect(mockFetch).toHaveBeenCalledTimes(2);
    expect(mockFetch).toHaveBeenCalledWith("/v1/legislation/eli/test-eli");
    expect(mockFetch).toHaveBeenCalledWith("/v1/test-content-url.html", {
      headers: {
        Accept: "text/html",
      },
    });
  });

  it("has no parts if the norm doesn't have them", async () => {
    mockHtml(`<div class="akn-act"><div class="akn-body">Content</div></div>`);

    const { data } = await useFetchNormContent(expressionEli);

    expect(data.value?.html.parts).toEqual({
      titel: undefined,
      amtlicheFussnoten: undefined,
      nichtamtlicheFussnoten: undefined,
      inhaltsuebersicht: undefined,
      besondererHinweis: undefined,
    });
    expect(data.value?.html.text.amtlicheFussnotenLength).toBe(0);
  });

  it("gets the preface from the document header", async () => {
    // Output of the backend XSLT for a preface container, see
    // backend/src/test/resources/data/XsltTransformerServiceTest/container.html
    const container = `<div class="akn-container" id="einleitung-1_dokcontainer-1">
      <p id="einleitung-1_dokcontainer-1_text-1">Diese Verordnung dient der Umsetzung der Richtlinie 01/01/EG</p>
    </div>`;
    mockHtml(`<div class="akn-act">
  <section class="dokumentenkopf" id="einleitung-1">
    ${container}
  </section>
</div>`);

    const { data } = await useFetchNormContent(expressionEli);

    expect(data.value?.html.parts.besondererHinweis).toBe(container);
  });

  it("only uses footnotes from the document header for the heading", async () => {
    mockHtml(`
      <section class="dokumentenkopf"><h1 class="titel">Title</h1></section>
      <div class="akn-body">
        <div class="fussnoten">Footnote in the body</div>
        <ul class="nichtamtliche-fussnoten"><li>Note in the body</li></ul>
      </div>`);

    const { data } = await useFetchNormContent(expressionEli);

    expect(data.value?.html.parts.amtlicheFussnoten).toBeUndefined();
    expect(data.value?.html.text.amtlicheFussnotenLength).toBe(0);
    expect(data.value?.html.parts.nichtamtlicheFussnoten).toBeUndefined();
  });

  it("passes every link to the link rewriter", async () => {
    mockHtml(`
      <section class="dokumentenkopf">
        <ul class="nichtamtliche-fussnoten"><li><a href="/in/header">link</a></li></ul>
      </section>
      <div class="akn-body">
        <a href="#anchor">anchor</a>
        <a>no href</a>
        <a href="regelungstext-1/art-z1.html">article</a>
      </div>`);
    // useAsyncData keeps the handler of the first call for a key, so tests
    // with their own link rewriter use their own ELI
    const rewriteLink = vi.fn((href: string | null) => href);

    await useFetchNormContent("every-link-eli", { rewriteLink });

    expect(rewriteLink.mock.calls).toEqual([
      ["/in/header"],
      ["#anchor"],
      [null],
      ["regelungstext-1/art-z1.html"],
    ]);
  });

  it("rewrites links in the parts taken from the document header", async () => {
    mockHtml(`
      <section class="dokumentenkopf">
        <ul class="nichtamtliche-fussnoten"><li><a href="/in/header">link</a></li></ul>
      </section>`);

    const { data } = await useFetchNormContent("header-link-eli", {
      rewriteLink: (href) => (href ? `/rewritten${href}` : null),
    });

    expect(data.value?.html.parts.nichtamtlicheFussnoten).toContain(
      'href="/rewritten/in/header"',
    );
  });

  it("removes the href if the link rewriter returns nothing", async () => {
    mockHtml(`<div class="akn-body"><a href="/somewhere">link</a></div>`);

    const { data } = await useFetchNormContent("removed-link-eli", {
      rewriteLink: () => null,
    });

    expect(data.value?.html.body).toContain("<a>link</a>");
  });

  describe("article", () => {
    const articleEId = "eid-1";

    it("should fetch JSON and HTML data for articles", async () => {
      mockHtml(
        `<h2 class="einzelvorschrift">§ 1 Some article</h2><div>Test HTML content</div>`,
      );

      const { data } = await useFetchNormArticleContent(
        expressionEli,
        articleEId,
      );
      expect(data.value?.legislation).toEqual(mockMetadata);
      expect(data.value?.html.parts.ueberschrift).toBe("§ 1 Some article");
      expect(data.value?.html.text.headline).toBe("§ 1 Some article");
      expect(data.value?.html.body).toContain("<div>Test HTML content</div>");

      expect(mockFetch).toHaveBeenCalledTimes(2);
      expect(mockFetch).toHaveBeenCalledWith("/v1/legislation/eli/test-eli");

      expect(mockFetch).toHaveBeenCalledWith(
        "/v1/test-content-url/eid-1.html",
        {
          headers: {
            Accept: "text/html",
          },
        },
      );
    });

    it("takes the heading out of the body", async () => {
      mockHtml(
        `<h2 class="einzelvorschrift">§ 1 Some article</h2><div>Test HTML content</div>`,
      );

      const { data } = await useFetchNormArticleContent(
        expressionEli,
        articleEId,
      );

      expect(data.value?.html.body).toBe("<div>Test HTML content</div>");
    });

    it("keeps the content of the heading, but not the heading element", async () => {
      mockHtml(
        `<h2 class="einzelvorschrift"><span class="akn-num">§ 1</span> <b>Some</b> article</h2><div>Text</div>`,
      );

      const { data } = await useFetchNormArticleContent(
        expressionEli,
        articleEId,
      );

      expect(data.value?.html.parts.ueberschrift).toBe(
        '<span class="akn-num">§ 1</span> <b>Some</b> article',
      );
      expect(data.value?.html.text.headline).toBe("§ 1 Some article");
    });

    it("has no heading if the article doesn't have one", async () => {
      mockHtml(`<div>Test HTML content</div>`);

      const { data } = await useFetchNormArticleContent(
        expressionEli,
        articleEId,
      );

      expect(data.value?.html.parts.ueberschrift).toBeUndefined();
      expect(data.value?.html.text.headline).toBeUndefined();
      expect(data.value?.html.body).toBe("<div>Test HTML content</div>");
    });

    describe("first paragraph", () => {
      it.each([
        [
          "is the text of the first paragraph",
          "<p>Hello world</p><p>Second</p>",
          "Hello world",
        ],
        ["has no markup", "<p>Hello <b>world</b></p>", "Hello world"],
        ["skips paragraphs without text", "<p>   </p><p>Second</p>", "Second"],
        [
          "is missing if there is no paragraph",
          "<div>no paragraph here</div>",
          undefined,
        ],
        [
          "is missing if the only paragraph has just whitespace",
          "<p>   </p>",
          undefined,
        ],
      ])("%s", async (_, body, expected) => {
        mockHtml(body);

        const { data } = await useFetchNormArticleContent(
          expressionEli,
          articleEId,
        );

        expect(data.value?.html.text.firstParagraph).toBe(expected);
      });
    });
  });

  it("should throw an error if contentUrl is missing", async () => {
    const mockMetadataWithouContentUrl = {
      encoding: [
        {
          "@id": "test-encoding-id",
          encodingFormat: "application/json",
        } as Partial<LegislationManifestation>,
      ],
    };

    mockFetch.mockReturnValueOnce(mockMetadataWithouContentUrl);

    const { error } = await useFetchNormContent(expressionEli);
    expect(error.value?.message).toEqual("contentUrl is missing");
    expect(mockFetch).toHaveBeenCalledTimes(1);
    expect(mockFetch).toHaveBeenCalledWith("/v1/legislation/eli/test-eli");
  });

  it("does not return partial data when the HTML request fails", async () => {
    mockFetch.mockReturnValueOnce(mockMetadata);
    mockFetch.mockRejectedValueOnce(new Error("HTML request failed"));

    const { data, error } = await useFetchNormContent(expressionEli);

    expect(data.value).toBeUndefined();
    expect(error.value?.message).toBe("HTML request failed");
    expect(mockFetch).toHaveBeenCalledTimes(2);
  });

  it.each([
    ["simple footnote", 15],
    ["<span>with html</span>", 9],
    ["\n   <span>With\n  whitespace  \n</span>   \n", 15],
  ])(
    "returns the text length for authorial note '%s'",
    async (footnote, expectedLength) => {
      mockFetch.mockReturnValueOnce(mockMetadata);
      mockFetch.mockReturnValueOnce(
        `<section class="dokumentenkopf"><div class="fussnoten">${footnote}</div></section>`,
      );

      const { data } = await useFetchNormContent(expressionEli);
      expect(data.value?.html.text.amtlicheFussnotenLength).toBe(
        expectedLength,
      );
    },
  );

  it("inserts line breaks between consecutive bracketed blocks in footnotes", async () => {
    mockFetch.mockReturnValueOnce(mockMetadata);
    mockFetch.mockReturnValueOnce(
      `<section class="dokumentenkopf"><ul class="nichtamtliche-fussnoten"><li class="fussnote"><p>(+++ Textnachweis ab: 1.1.2000 +++) (+++ Zur Anwendung vgl. § 5 +++)</p></li></ul></section>`,
    );

    const { data } = await useFetchNormContent(expressionEli);
    expect(data.value?.html.parts.nichtamtlicheFussnoten).toContain(
      "(+++ Textnachweis ab: 1.1.2000 +++)<br>(+++ Zur Anwendung vgl. § 5 +++)",
    );
  });

  it("rewrites links", async () => {
    mockFetch.mockReturnValueOnce(mockMetadata);
    mockFetch.mockReturnValueOnce(
      `<html><body><a href="/original/path">link</a></body></html>`,
    );

    const { data } = await useFetchNormContent("rewrite-test-eli", {
      rewriteLink: (href) => (href ? `/rewritten${href}` : null),
    });

    expect(data.value?.html.body).toContain(`href="/rewritten/original/path"`);
  });

  const preambleWithTocHtml = `
    <section class="eingangsformel" id="praeambel-n1">
      <section class="eingangsformel" id="praeambel-n1_formel-n1">
        <p id="praeambel-n1_formel-n1_text-n1">Der Bundestag hat …</p>
        <ul class="nichtamtliche-fussnoten">
          <li class="fussnote">
            <p id="meta-n1_editfnote-n1_text-n1">Eingangsformel: Eingangsformel Fußnote</p>
          </li>
        </ul>
      </section>
      <div class="inhaltsuebersicht" id="praeambel-n1_blockcontainer-n1">
        <span class="akn-heading">Inhaltsübersicht</span>
        <div class="official-toc">
          <div class="level-1"><span class="akn-span">Abschnitt 1</span></div>
        </div>
        <ul class="nichtamtliche-fussnoten">
          <li class="fussnote">
            <p id="meta-n1_editfnote-n2_text-n1">Inhaltsübersicht: präambel Fußnote</p>
          </li>
        </ul>
      </div>
    </section>`;

  it("adds official toc footnotes to the official toc", async () => {
    mockFetch.mockReturnValueOnce(mockMetadata);
    mockFetch.mockReturnValueOnce(preambleWithTocHtml);

    const { data } = await useFetchNormContent(expressionEli);

    const parser = new DOMParser();
    const doc = parser.parseFromString(
      data.value?.html.parts.inhaltsuebersicht ?? "",
      "text/html",
    );

    expect(doc.querySelector(".official-toc")).not.toBeNull();
    expect(doc.querySelector(".fussnote")).not.toBeNull();
    expect(
      doc.querySelector("#meta-n1_editfnote-n2_text-n1")?.textContent,
    ).toBe("Inhaltsübersicht: präambel Fußnote");
  });

  it("keeps Eingangsformel footnotes out of the official toc", async () => {
    mockFetch.mockReturnValueOnce(mockMetadata);
    mockFetch.mockReturnValueOnce(preambleWithTocHtml);

    const { data } = await useFetchNormContent(expressionEli);

    expect(data.value?.html.parts.inhaltsuebersicht).not.toContain(
      "Eingangsformel: Eingangsformel Fußnote",
    );

    expect(data.value?.html.body).toContain(
      "Eingangsformel: Eingangsformel Fußnote",
    );
  });

  it("removes the whole document header from the body", async () => {
    mockHtml(`
      <div class="akn-act">
        <section class="dokumentenkopf">
          <div class="dokumententitel">
            <h1 class="titel">Title</h1>
            <h1 class="kurztitel">Short title</h1>
          </div>
          <div><span class="ausfertigung-datum">27.05.2000</span></div>
        </section>
        <div class="akn-body">Content</div>
      </div>`);

    const { data } = await useFetchNormContent(expressionEli);

    expect(data.value?.html.parts.titel).toBe('<h1 class="titel">Title</h1>');
    expect(data.value?.html.body).not.toContain("dokumentenkopf");
    expect(data.value?.html.body).not.toContain("Short title");
    expect(data.value?.html.body).not.toContain("27.05.2000");
    expect(data.value?.html.body).toContain("Content");
  });

  it("removes the proprietary metadata from the body", async () => {
    mockHtml(`
      <section class="akn-proprietary">
        <dl><dt>Standangabe</dt><dd class="ris-standangabe" data-type="stand">Stand</dd></dl>
      </section>
      <div class="akn-body">Content</div>`);

    const { data } = await useFetchNormContent(expressionEli);

    expect(data.value?.html.body).not.toContain("akn-proprietary");
    expect(data.value?.html.body).toContain("Content");
  });

  it("removes the official table of contents and its heading from the body", async () => {
    mockHtml(preambleWithTocHtml);

    const { data } = await useFetchNormContent(expressionEli);

    expect(data.value?.html.body).not.toContain("inhaltsuebersicht");
    expect(data.value?.html.body).not.toContain("Inhaltsübersicht");
    expect(data.value?.html.body).toContain("Der Bundestag hat …");
  });

  it("keeps the header of an attachment in the body", async () => {
    mockHtml(`
      <div class="akn-act">
        <section class="dokumentenkopf"><h1 class="titel">Title</h1></section>
        <div class="akn-body">Content</div>
        <div class="akn-attachments">
          <div class="akn-attachment"><div class="akn-doc">
            <section class="dokumentenkopf">
              <h2 class="einzelvorschrift">Anlage 1</h2>
              <ul class="nichtamtliche-fussnoten"><li>(+++ A +++) (+++ B +++)</li></ul>
            </section>
          </div></div>
        </div>
      </div>`);

    const { data } = await useFetchNormContent(expressionEli);

    expect(data.value?.html.parts.titel).toBe('<h1 class="titel">Title</h1>');
    expect(data.value?.html.parts.nichtamtlicheFussnoten).toBeUndefined();
    expect(data.value?.html.body).toContain("Anlage 1");
    expect(data.value?.html.body).toContain("(+++ A +++) (+++ B +++)");
  });

  it("is not empty if akn-body has content", async () => {
    mockFetch.mockReturnValueOnce(mockMetadata);
    mockFetch.mockReturnValueOnce(
      `<html><body><div class="akn-act"><div class="akn-body">Content</div></div></body></html>`,
    );

    const { data } = await useFetchNormContent(expressionEli);
    expect(data.value?.html.isEmpty).toBe(false);
  });

  it("is empty if akn-body div is empty", async () => {
    mockFetch.mockReturnValueOnce(mockMetadata);
    mockFetch.mockReturnValueOnce(
      `<html><body><div class="akn-act"><div class="akn-body"></div></div></body></html>`,
    );

    const { data } = await useFetchNormContent(expressionEli);
    expect(data.value?.html.isEmpty).toBe(true);
  });
});
