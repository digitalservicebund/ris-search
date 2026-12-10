import { renderSuspended } from "@nuxt/test-utils/runtime";
import { userEvent } from "@testing-library/user-event";
import { screen, within } from "@testing-library/vue";
import type { FetchHook } from "ofetch";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import type { ArtikelFassung, LegislationExpression } from "~/types/api.ts";
import ArtikelFassungenList from "./ArtikelFassungenList.vue";

const { mockFetch } = vi.hoisted(() => {
  return {
    mockFetch: vi.fn(),
  };
});

vi.mock("~/plugins/risBackend", () => ({
  default: defineNuxtPlugin(() => ({ provide: { risBackend: mockFetch } })),
  extendOnRequest: (...cbs: FetchHook[]) => cbs,
}));

function createFassung(identifier: string, temporalCoverage: string | null): ArtikelFassung {
  return {
    "@id": identifier,
    eId: "art-1",
    name: "§ 1",
    temporalCoverage,
    revision: identifier,
    encoding: [
      {
        "@id": "",
        contentUrl: `/v1/legislation/${identifier}.html`,
        encodingFormat: "text/html",
        inLanguage: "deu",
      },
    ],
  };
}

const currentLegislationIdentifier = "eli/bund/bgbl-1/2000/s001/2020-01-01/1/deu";

const futureFassung = createFassung(
  "eli/bund/bgbl-1/2000/s001/2031-01-01/1/deu#art-1",
  "2031-01-01/..",
);
const currentFassung = createFassung(
  "eli/bund/bgbl-1/2000/s001/2020-01-01/1/deu#art-1",
  "2020-01-01/2030-12-31",
);
const pastFassung = createFassung(
  "eli/bund/bgbl-1/2000/s001/2000-01-01/1/deu#art-1",
  "2000-01-05/2019-12-31",
);

function createGesamtausgabe(legislationIdentifier: string, temporalCoverage: string) {
  return {
    "@id": `/v1/legislation/${legislationIdentifier}`,
    legislationIdentifier,
    temporalCoverage,
  } as LegislationExpression;
}

const gesamtausgabe = createGesamtausgabe(
  "eli/bund/bgbl-1/2000/s001/2031-01-01/1/deu",
  "2031-01-01/..",
);

function mockBackend({
  html = "<p>Norm content</p>",
  gesamtausgaben = [gesamtausgabe],
}: { html?: string; gesamtausgaben?: LegislationExpression[] } = {}) {
  mockFetch.mockImplementation(async (url: string) =>
    url.endsWith("/legislations")
      ? { member: gesamtausgaben }
      : `<html><body>${html}</body></html>`,
  );
}

function props(fassungen: ArtikelFassung[] = [pastFassung, currentFassung, futureFassung]) {
  return {
    currentLegislationIdentifier,
    currentFassungId: currentFassung.revision!,
    fassungen,
  };
}

function rowsWithoutDates() {
  return screen
    .getAllByRole("listitem")
    .filter((row) => within(row).queryAllByText(/\d{2}\.\d{2}\.\d{4}/).length === 0);
}

describe("ArtikelFassungenList", () => {
  beforeEach(() => {
    mockFetch.mockReset();
    // jsdom doesn't implement scrolling
    Element.prototype.scrollIntoView = vi.fn();
  });

  afterEach(() => {
    // @ts-expect-error restore jsdom's state, which has no implementation
    delete Element.prototype.scrollIntoView;
  });

  it("lists fassungen, sorted by date, newest first", async () => {
    await renderSuspended(ArtikelFassungenList, { props: props() });

    const rows = screen.getAllByRole("listitem");
    expect(rows).toHaveLength(3);

    expect(within(rows[0]!).getByText("01.01.2031")).toBeInTheDocument();

    expect(within(rows[1]!).getByText("01.01.2020")).toBeInTheDocument();
    expect(within(rows[1]!).getByText("31.12.2030")).toBeInTheDocument();

    expect(within(rows[2]!).getByText("05.01.2000")).toBeInTheDocument();
    expect(within(rows[2]!).getByText("31.12.2019")).toBeInTheDocument();
  });

  describe("with fassungen without temporal coverage", () => {
    // Two of them next to dated ones, so that the sort compares entries with and without
    // temporal coverage on both sides
    const fassungenWithoutCoverage = ["2040", "2041"].map((year) =>
      createFassung(`eli/bund/bgbl-1/2000/s001/${year}-01-01/1/deu#art-1`, null),
    );

    it("shows a placeholder for both dates", async () => {
      await renderSuspended(ArtikelFassungenList, {
        props: props([...fassungenWithoutCoverage, pastFassung, futureFassung]),
      });

      expect(screen.getAllByRole("listitem")).toHaveLength(4);
      const rows = rowsWithoutDates();
      expect(rows).toHaveLength(2);
      for (const row of rows) {
        expect(within(row).getAllByText("—")).toHaveLength(2);
      }
    });

    it("still loads the content when such a fassung is expanded", async () => {
      mockBackend();
      const user = userEvent.setup();
      await renderSuspended(ArtikelFassungenList, {
        props: props([...fassungenWithoutCoverage, pastFassung, futureFassung]),
      });

      const row = rowsWithoutDates()[0]!;
      await user.click(within(row).getAllByText("—")[0]!);

      expect(await within(row).findByText("Norm content")).toBeVisible();
    });
  });

  it("joins the dates with a dash when both exist", async () => {
    await renderSuspended(ArtikelFassungenList, {
      props: props([pastFassung, currentFassung]),
    });

    for (const row of screen.getAllByRole("listitem")) {
      expect(within(row).getByText("–")).toHaveAttribute("aria-hidden", "true");
    }
  });

  it.each([
    ["from", "../2019-12-31"],
    ["to", "2031-01-01/.."],
  ])(
    "shows no placeholder and no dash for a missing %s date on desktop",
    async (_, temporalCoverage) => {
      await renderSuspended(ArtikelFassungenList, {
        props: props([createFassung("eli/bund/test#art-1", temporalCoverage)]),
      });

      const row = screen.getByRole("listitem");
      expect(within(row).getByText("—")).toHaveClass("md:hidden");
      expect(within(row).queryByText("–")).not.toBeInTheDocument();
    },
  );

  it("shows the column labels as a header, but keeps it from SR", async () => {
    await renderSuspended(ArtikelFassungenList, { props: props() });

    expect(screen.getByText("Gültig ab")).toBeInTheDocument();
    expect(screen.getByText("Gültig bis")).toBeInTheDocument();

    // Only the 3 fassung rows are exposed to screen readers, not the header
    expect(screen.getAllByRole("listitem")).toHaveLength(3);
  });

  it("marks the current fassung as the current entry", async () => {
    await renderSuspended(ArtikelFassungenList, { props: props() });

    const currentRow = screen.getByRole("listitem", { current: true });
    expect(currentRow).toHaveTextContent("01.01.2020");
    expect(currentRow).toHaveTextContent("31.12.2030");
  });

  it("shows only the Gesamtausgaben, not the content, of the current fassung", async () => {
    mockBackend();
    const user = userEvent.setup();
    await renderSuspended(ArtikelFassungenList, { props: props() });

    await user.click(screen.getByText("01.01.2020"));

    expect(await screen.findByRole("link", { name: /^Gesamtausgabe/ })).toBeVisible();
    expect(screen.queryByText("Norm content")).not.toBeInTheDocument();
  });

  it("opens the Gesamtausgaben selection of the current fassung right away", async () => {
    mockBackend({
      gesamtausgaben: [
        gesamtausgabe,
        createGesamtausgabe(currentLegislationIdentifier, "2020-01-01/.."),
      ],
    });
    const user = userEvent.setup();
    await renderSuspended(ArtikelFassungenList, { props: props() });

    await user.click(screen.getByText("01.01.2020"));

    expect(screen.getByRole("list", { name: "Gesamtausgaben" })).toBeVisible();
  });

  it("treats no fassung as current when none has the current revision", async () => {
    mockBackend();
    const user = userEvent.setup();
    await renderSuspended(ArtikelFassungenList, {
      props: { ...props(), currentFassungId: "eli/bund/other#art-1" },
    });

    expect(screen.queryByRole("listitem", { current: true })).not.toBeInTheDocument();

    await user.click(screen.getByText("01.01.2020"));

    expect(await screen.findByText("Norm content")).toBeVisible();
  });

  it("renders the other fassungen as a closed accordion by default", async () => {
    await renderSuspended(ArtikelFassungenList, { props: props() });

    const rows = screen.getAllByRole("listitem");
    const futureFassungRow = rows[0]!;
    const pastFassungRow = rows[2]!;

    expect(within(futureFassungRow).queryByRole("status")).not.toBeInTheDocument();
    expect(within(pastFassungRow).queryByRole("status")).not.toBeInTheDocument();
  });

  it("shows a loading spinner while the content is being fetched", async () => {
    mockFetch.mockReturnValue(new Promise(() => {}));
    const user = userEvent.setup();
    await renderSuspended(ArtikelFassungenList, { props: props() });
    const futureFassungRow = screen.getAllByRole("listitem")[0]!;

    await user.click(within(futureFassungRow).getByText("01.01.2031"));

    expect(within(futureFassungRow).getByLabelText("Ladestatus")).toBeVisible();
  });

  it("loads the HTML and Gesamtausgaben of the expanded fassung", async () => {
    mockBackend();
    const user = userEvent.setup();
    await renderSuspended(ArtikelFassungenList, { props: props() });

    await user.click(screen.getByText("01.01.2031"));

    expect(mockFetch).toHaveBeenCalledWith(
      "/v1/legislation/eli/bund/bgbl-1/2000/s001/2031-01-01/1/deu#art-1.html",
      { headers: { Accept: "text/html" } },
    );
    expect(mockFetch).toHaveBeenCalledWith(
      "/v1/article/eli/bund/bgbl-1/2000/s001/2031-01-01/1/deu#art-1/legislations",
    );
  });

  it("lets the user pick from a table when there are multiple Gesamtausgaben", async () => {
    const identifiers = [
      "eli/bund/bgbl-1/2000/s001/2031-01-01/1/deu",
      "eli/bund/bgbl-1/2000/s001/2020-01-01/1/deu",
    ];
    mockBackend({
      gesamtausgaben: [
        createGesamtausgabe(identifiers[0]!, "2031-01-01/.."),
        createGesamtausgabe(identifiers[1]!, "2020-01-01/2030-12-31"),
      ],
    });
    const user = userEvent.setup();
    await renderSuspended(ArtikelFassungenList, { props: props() });

    await user.click(screen.getByText("01.01.2031"));

    expect(screen.queryByRole("link", { name: /öffnen$/ })).not.toBeInTheDocument();
    expect(screen.queryByRole("list", { name: "Gesamtausgaben" })).not.toBeInTheDocument();

    // The mobile drawer trigger has the same name but opens a dialog
    const accordionButton = screen
      .getAllByRole("button", { name: "Gesamtausgabe auswählen" })
      .find((button) => !button.hasAttribute("aria-haspopup"))!;
    await user.click(accordionButton);

    const table = screen.getByRole("list", { name: "Gesamtausgaben" });
    // header row is hidden
    expect(within(table).queryByText("Gültig ab")).not.toBeInTheDocument();
    const hrefs = within(table)
      .getAllByRole("link")
      .map((link) => link.getAttribute("href"));
    expect(hrefs).toEqual([
      `/gesetze/${identifiers[0]}/art-1`,
      `/gesetze/${identifiers[1]}/art-1#top`,
    ]);
  });

  it("marks the Gesamtausgabe currently displayed as the current page", async () => {
    const currentGesamtausgabe = createGesamtausgabe(
      currentLegislationIdentifier,
      "2020-01-01/2030-12-31",
    );
    mockBackend({ gesamtausgaben: [gesamtausgabe, currentGesamtausgabe] });
    const user = userEvent.setup();
    await renderSuspended(ArtikelFassungenList, { props: props() });

    await user.click(screen.getByText("01.01.2031"));
    // The mobile drawer trigger has the same name but opens a dialog
    const accordionButton = screen
      .getAllByRole("button", { name: "Gesamtausgabe auswählen" })
      .find((button) => !button.hasAttribute("aria-haspopup"))!;
    await user.click(accordionButton);

    const table = screen.getByRole("list", { name: "Gesamtausgaben" });
    const [otherLink, currentLink] = within(table).getAllByRole("link");
    expect(otherLink).not.toHaveAttribute("aria-current");
    expect(currentLink).toHaveAttribute("aria-current", "page");
  });

  describe("with a date filter", () => {
    const earlierIdentifier = "eli/bund/bgbl-1/2000/s001/2031-01-01/1/deu";
    const laterIdentifier = "eli/bund/bgbl-1/2000/s001/2032-01-01/1/deu";

    beforeEach(() => {
      mockBackend({
        gesamtausgaben: [
          createGesamtausgabe(earlierIdentifier, "2031-01-01/2031-12-31"),
          createGesamtausgabe(laterIdentifier, "2032-01-01/.."),
        ],
      });
    });

    it("lists only the fassung valid on the filter date", async () => {
      await renderSuspended(ArtikelFassungenList, {
        props: { ...props(), dateFilter: "2010-06-01" },
      });

      const row = screen.getByRole("listitem");
      expect(within(row).getByText("05.01.2000")).toBeInTheDocument();
      expect(within(row).getByText("31.12.2019")).toBeInTheDocument();
    });

    it("links only the Gesamtausgabe valid on the filter date", async () => {
      const { rerender } = await renderSuspended(ArtikelFassungenList, {
        props: props(),
      });

      await rerender({ ...props(), dateFilter: "2031-06-01" });

      expect(
        await screen.findByRole("link", {
          name: "Gesamtausgabe vom 01.01.2031 - 31.12.2031 öffnen",
        }),
      ).toHaveAttribute("href", `/gesetze/${earlierIdentifier}/art-1`);
      expect(
        screen.queryByRole("button", { name: "Gesamtausgabe auswählen" }),
      ).not.toBeInTheDocument();
    });

    it("updates the linked Gesamtausgabe when the filter date changes", async () => {
      const { rerender } = await renderSuspended(ArtikelFassungenList, {
        props: props(),
      });
      await rerender({ ...props(), dateFilter: "2031-06-01" });
      await screen.findByRole("link", { name: /^Gesamtausgabe/ });

      await rerender({ ...props(), dateFilter: "2032-06-01" });

      expect(
        screen.getByRole("link", {
          name: "Gesamtausgabe vom 01.01.2032 öffnen",
        }),
      ).toHaveAttribute("href", `/gesetze/${laterIdentifier}/art-1`);
    });
  });

  it("shows the fetched HTML once it becomes available", async () => {
    mockBackend();
    const user = userEvent.setup();
    await renderSuspended(ArtikelFassungenList, { props: props() });
    const futureFassungRow = screen.getAllByRole("listitem")[0]!;

    await user.click(within(futureFassungRow).getByText("01.01.2031"));

    expect(within(futureFassungRow).getByText("Norm content")).toBeVisible();
  });

  it("shows an error message when fetching the content fails", async () => {
    mockFetch.mockRejectedValue(new Error("request failed"));
    const user = userEvent.setup();
    await renderSuspended(ArtikelFassungenList, { props: props() });
    const futureFassungRow = screen.getAllByRole("listitem")[0]!;

    await user.click(within(futureFassungRow).getByText("01.01.2031"));

    const errorMessage = within(futureFassungRow).getByRole("alert");
    expect(errorMessage).toHaveTextContent("Es ist ein Fehler aufgetreten.");
  });

  it("hides the content again when the accordion is collapsed", async () => {
    mockFetch.mockReturnValue(new Promise(() => {}));
    const user = userEvent.setup();
    await renderSuspended(ArtikelFassungenList, { props: props() });
    const futureFassungRow = screen.getAllByRole("listitem")[0]!;
    const toggle = within(futureFassungRow).getByText("01.01.2031");

    await user.click(toggle);
    expect(within(futureFassungRow).getByLabelText("Ladestatus")).toBeVisible();

    await user.click(toggle);

    expect(within(futureFassungRow).queryByLabelText("Ladestatus")).not.toBeInTheDocument();
  });

  it("shows a placeholder when there are no fassungen", async () => {
    await renderSuspended(ArtikelFassungenList, { props: props([]) });

    expect(screen.getByText("Keine Ergebnisse gefunden")).toBeInTheDocument();
    expect(screen.queryAllByRole("group")).toHaveLength(0);
  });

  it("does not announce anything before the fassungen change", async () => {
    await renderSuspended(ArtikelFassungenList, { props: props() });

    expect(screen.getByRole("status")).toHaveTextContent("");
  });

  it("announces when the fassungen change to none", async () => {
    const { rerender } = await renderSuspended(ArtikelFassungenList, {
      props: props(),
    });

    await rerender(props([]));

    expect(screen.getByRole("status")).toHaveTextContent("Keine Ergebnisse gefunden");
  });

  it("announces how many fassungen there are once there are some again", async () => {
    mockBackend();
    const { rerender } = await renderSuspended(ArtikelFassungenList, {
      props: props([]),
    });

    await rerender(props([pastFassung]));
    // the only row expands, so wait for its loading spinner to go away
    await screen.findByText("Norm content");

    expect(screen.getByRole("status")).toHaveTextContent("1 Fassung");

    await rerender(props());

    expect(screen.getByRole("status")).toHaveTextContent("3 Fassungen");
  });

  it("closes the previously expanded row when another one is expanded", async () => {
    mockFetch.mockImplementation(async (url: string) => {
      if (url.endsWith("/legislations")) return { member: [gesamtausgabe] };
      return url.includes("2031")
        ? "<html><body>Future content</body></html>"
        : "<html><body>Past content</body></html>";
    });
    const user = userEvent.setup();
    await renderSuspended(ArtikelFassungenList, { props: props() });

    await user.click(screen.getByText("01.01.2031"));
    await user.click(screen.getByText("05.01.2000"));

    expect(screen.queryByText("Future content")).not.toBeInTheDocument();
    expect(screen.getByText("Past content")).toBeVisible();
  });

  it("keeps the row expanded when clicking inside its content", async () => {
    mockBackend();
    const user = userEvent.setup();
    await renderSuspended(ArtikelFassungenList, { props: props() });

    await user.click(screen.getByText("01.01.2031"));
    await user.click(screen.getByText("Norm content"));

    expect(screen.getByText("Norm content")).toBeVisible();
  });

  it("expands the only remaining row when filtering and collapses it again when the filter is cleared", async () => {
    mockBackend();
    const { rerender } = await renderSuspended(ArtikelFassungenList, {
      props: props(),
    });

    await rerender({ ...props(), dateFilter: "2010-06-01" });

    expect(await screen.findByText("Norm content")).toBeVisible();

    await rerender({ ...props(), dateFilter: undefined });

    expect(screen.queryByText("Norm content")).not.toBeInTheDocument();
  });

  it("expands the current fassung when it is the only remaining row", async () => {
    mockBackend({
      gesamtausgaben: [createGesamtausgabe(currentLegislationIdentifier, "2020-01-01/..")],
    });
    const { rerender } = await renderSuspended(ArtikelFassungenList, {
      props: props(),
    });

    await rerender({ ...props(), dateFilter: "2025-06-01" });

    expect(await screen.findByRole("link", { name: /^Zum Text-Tab/ })).toBeVisible();
  });
});
