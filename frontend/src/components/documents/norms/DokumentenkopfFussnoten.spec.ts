import { renderSuspended } from "@nuxt/test-utils/runtime";
import { userEvent } from "@testing-library/user-event";
import { screen } from "@testing-library/vue";
import { describe, expect, it } from "vitest";
import type { ProcessedHtml } from "~/utils/html/processHtml";
import DokumentenkopfFussnoten from "./DokumentenkopfFussnoten.vue";

describe("DokumentenkopfFussnoten", () => {
  it("shows short footnotes in full", async () => {
    await renderSuspended(DokumentenkopfFussnoten, {
      props: {
        html: "content" as ProcessedHtml,
        textLength: 100,
      },
    });

    expect(screen.getByText("content")).toBeInTheDocument();
    expect(screen.queryByRole("button")).not.toBeInTheDocument();
  });

  it("shows a button to display longer footnotes", async () => {
    const user = userEvent.setup();

    await renderSuspended(DokumentenkopfFussnoten, {
      props: {
        html: "longer content" as ProcessedHtml,
        textLength: 500,
      },
    });

    await user.click(screen.getByRole("button", { name: "Fußnote anzeigen" }));

    expect(screen.getAllByText("longer content")[0]).toBeVisible();

    await user.click(
      screen.getByRole("button", { name: "Fußnote ausblenden" }),
    );

    expect(screen.queryAllByText("longer content")[0]).not.toBeVisible();
  });

  it.each([
    ["shows footnotes up to three lines in full", 180, false],
    ["shows a button for footnotes longer than three lines", 181, true],
  ])("%s", async (_, length, hasButton) => {
    await renderSuspended(DokumentenkopfFussnoten, {
      props: { html: "content" as ProcessedHtml, textLength: length },
    });

    expect(screen.queryByRole("button") !== null).toBe(hasButton);
  });

  it("shows footnotes without a text length in full", async () => {
    await renderSuspended(DokumentenkopfFussnoten, {
      props: { html: "content" as ProcessedHtml },
    });

    expect(screen.queryByRole("button")).not.toBeInTheDocument();
  });
});
