import { renderSuspended } from "@nuxt/test-utils/runtime";
import { screen } from "@testing-library/vue";
import type { ZitierungenSection } from "~/utils/zitierungen";
import Zitierungen from "./Zitierungen.vue";

const sections: ZitierungenSection[] = [
  {
    heading: "Diese Entscheidung wird zitiert in",
    groups: [
      { heading: "Gerichtsentscheidungen", links: [{ text: "BGH — 1 ZR 1/24" }] },
      { heading: "Literaturnachweise", links: [{ text: "Müller; NJW 2024, 1" }] },
    ],
  },
  {
    heading: "Diese Entscheidung zitiert",
    groups: [{ heading: "Gerichtsentscheidungen", links: [{ text: "BVerfG — 1 BvR 1/24" }] }],
  },
];

describe("Zitierungen", () => {
  it("renders sections and groups with their headings", async () => {
    await renderSuspended(Zitierungen, { props: { sections } });

    expect(
      screen.getAllByRole("heading", { level: 3 }).map((heading) => heading.textContent?.trim()),
    ).toEqual(["Diese Entscheidung wird zitiert in", "Diese Entscheidung zitiert"]);
    expect(
      screen.getAllByRole("heading", { level: 4 }).map((heading) => heading.textContent?.trim()),
    ).toEqual(["Gerichtsentscheidungen", "Literaturnachweise", "Gerichtsentscheidungen"]);
  });

  it("renders all entries in order", async () => {
    await renderSuspended(Zitierungen, { props: { sections } });

    expect(screen.getAllByRole("listitem").map((item) => item.textContent?.trim())).toEqual([
      "BGH — 1 ZR 1/24",
      "Müller; NJW 2024, 1",
      "BVerfG — 1 BvR 1/24",
    ]);
  });

  it("renders entries with a target as links and others as text", async () => {
    await renderSuspended(Zitierungen, {
      props: {
        sections: [
          {
            heading: "Dieses Dokument zitiert",
            groups: [
              {
                heading: "Gerichtsentscheidungen",
                links: [
                  { text: "BVerfG — 1 BvR 1/24", to: { path: "/gerichtsentscheidungen/KORE1" } },
                  { text: "BGH — 1 ZR 1/24" },
                ],
              },
            ],
          },
        ],
      },
    });

    expect(screen.getByRole("link", { name: "BVerfG — 1 BvR 1/24" })).toHaveAttribute(
      "href",
      "/gerichtsentscheidungen/KORE1",
    );
    expect(screen.getAllByRole("link")).toHaveLength(1);
    expect(screen.getByText("BGH — 1 ZR 1/24")).toBeInTheDocument();
  });

  it("renders nothing without sections", async () => {
    await renderSuspended(Zitierungen, { props: { sections: [] } });

    expect(screen.queryByRole("heading")).not.toBeInTheDocument();
    expect(screen.queryByRole("listitem")).not.toBeInTheDocument();
  });
});
