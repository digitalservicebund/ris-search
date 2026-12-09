import path from "node:path";
import { AxeBuilder } from "@axe-core/playwright";
import { expect, test } from "@playwright/test";
import { createHtmlReport } from "axe-html-reporter";
import { navigate } from "./utils/fixtures";

type TestPage = {
  name: string;
  url: string;
  tabs?: { name: string; heading?: RegExp }[];
  disabledRules?: string[];
};

const testPages: TestPage[] = [
  {
    name: "not found",
    url: "/404",
  },
  {
    name: "home",
    url: "/",
  },
  {
    name: "home v2",
    url: "/startseite-v2",
  },
  {
    name: "contact",
    url: "/kontakt",
  },
  {
    name: "imprint",
    url: "/impressum",
  },
  {
    name: "data protection",
    url: "/datenschutzerklaerung",
  },
  {
    name: "accessibility",
    url: "/barrierefreiheit",
  },
  {
    name: "cookie settings",
    url: "/cookie-einstellungen",
  },
  {
    name: "open source",
    url: "/open-source",
  },
  {
    name: "introduction",
    url: "/einfuehrung",
  },
  {
    name: "user tests",
    url: "/nutzungstests",
  },
  {
    name: "user tests data protection",
    url: "/nutzungstests-datenschutzerklaerung",
  },
  {
    name: "simple search - all documents",
    url: "/suche",
  },
  {
    name: "simple search - legislation",
    url: "/suche?documentKind=N",
  },
  {
    name: "simple search - caselaw",
    url: "/suche?documentKind=R",
  },
  {
    name: "advanced search",
    url: "/erweiterte-suche",
  },
  {
    name: "norm view",
    url: "/gesetze/eli/bund/bgbl-1/2020/s1126/2022-08-04/1/deu",
    // false positive: axe compares the tree item labels with the text of the
    // whole subtree, including nested child items
    disabledRules: ["label-content-name-mismatch"],
    tabs: [
      { name: "Details" },
      {
        name: "Gesamtausgaben",
        heading: /^Gesamtausgaben( sind noch nicht verfügbar)?$/,
      },
    ],
  },
  {
    name: "norm view - single article",
    url: "/gesetze/eli/bund/bgbl-1/2020/s1126/2022-08-04/1/deu/hauptteil-n1_abschnitt-n2_art-z1",
    // false positive: axe compares the tree item labels with the text of the
    // whole subtree, including nested child items
    disabledRules: ["label-content-name-mismatch"],
    tabs: [
      {
        name: "Fassungen",
        heading: /^(Weitere Fassungen dieser Einzelnorm|Fassungen sind noch nicht verfügbar)$/,
      },
    ],
  },
  {
    name: "caselaw view",
    url: "/gerichtsentscheidungen/STRE300770800",
    tabs: [{ name: "Details" }],
  },
  {
    name: "literature view",
    url: "/literaturnachweise/XXLU000000001",
    tabs: [{ name: "Details" }, { name: "Zitierungen" }],
  },
  {
    name: "administrative directive view",
    url: "/verwaltungsregelungen/KSNR000000001",
  },
  {
    name: "translations",
    url: "/translations",
  },
  {
    name: "translated norm",
    url: "/translations/CBG",
    tabs: [{ name: "Details" }],
  },
];

testPages.forEach(({ name, url, tabs, disabledRules = [] }) => {
  test(`"${name}" page should not have accessibility issues`, async ({ page }) => {
    await navigate(page, url);
    const tabsAnalysisResults = [];
    tabsAnalysisResults.push(
      await new AxeBuilder({ page })
        .exclude("nuxt-devtools-frame")
        .disableRules(disabledRules)
        .analyze(),
    );
    if (tabs) {
      for (const tab of tabs) {
        await page.getByRole("tab", { name: tab.name }).click();
        await expect(
          page.getByRole("heading", {
            name: tab.heading ?? tab.name,
            exact: true,
          }),
        ).toBeVisible();
        tabsAnalysisResults.push(
          await new AxeBuilder({ page })
            .exclude("nuxt-devtools-frame")
            .disableRules(disabledRules)
            .analyze(),
        );
      }
    }
    tabsAnalysisResults.forEach((result, index) => {
      const nameSuffix = index === 0 ? "" : ` - Tab ${index + 1}`;
      createHtmlReport({
        results: result,
        options: {
          outputDir: path.join("e2e", "test-results", "accessibility-results"),
          reportFileName: `${name} Page ${nameSuffix}.html`,
        },
      });
    });

    expect(tabsAnalysisResults.flatMap((r) => r.violations)).toEqual([]);
  });
});
