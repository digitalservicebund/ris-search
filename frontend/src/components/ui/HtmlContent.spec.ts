import { renderSuspended } from "@nuxt/test-utils/runtime";
import { screen } from "@testing-library/vue";
import { describe, expect, it } from "vitest";
import type { ProcessedHtml } from "../../utils/html/processHtml";
import HtmlContent from "./HtmlContent.vue";

const html = "<p>Text with <b>markup</b></p>" as ProcessedHtml;

describe("HtmlContent", () => {
  it("renders the HTML inside a div by default", async () => {
    const { container } = await renderSuspended(HtmlContent, {
      props: { html },
    });

    expect(container.innerHTML).toContain(
      "<div><p>Text with <b>markup</b></p></div>",
    );
  });

  it("renders the HTML inside the given element", async () => {
    await renderSuspended(HtmlContent, {
      props: { html: "Heading" as ProcessedHtml, as: "h1" },
    });

    expect(screen.getByRole("heading", { level: 1 })).toHaveTextContent(
      "Heading",
    );
  });

  it("passes attributes on to the element", async () => {
    await renderSuspended(HtmlContent, {
      props: { html },
      attrs: { class: "case-law", "data-testid": "content" },
    });

    expect(screen.getByTestId("content")).toHaveClass("case-law");
  });

  it("renders an empty element without HTML", async () => {
    await renderSuspended(HtmlContent, {
      attrs: { "data-testid": "content" },
    });

    expect(screen.getByTestId("content")).toBeEmptyDOMElement();
  });

  it("only accepts processed HTML", () => {
    // @ts-expect-error -- a plain string has not been processed
    const props: InstanceType<typeof HtmlContent>["$props"] = { html: "<p>" };
    expect(props).toBeDefined();
  });
});
