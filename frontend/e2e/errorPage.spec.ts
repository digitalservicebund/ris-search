import { expect, navigate, test } from "./utils/fixtures";

const documentPages = [
  {
    kind: "norm",
    category: "N",
    link: 'a[href^="/gesetze/eli/"]',
    html: /\/v1\/legislation\/eli\/.+\.html$/,
  },
  {
    kind: "court decision",
    category: "R",
    link: 'a[href^="/gerichtsentscheidungen/"]',
    html: /\/v1\/rechtsprechung\/.+\.html$/,
  },
  {
    kind: "literature",
    category: "L",
    link: 'a[href^="/literaturnachweise/"]',
    html: /\/v1\/literature\/.+\.html$/,
  },
  {
    kind: "administrative directive",
    category: "V",
    link: 'a[href^="/verwaltungsregelungen/"]',
    html: /\/v1\/administrative-directive\/.+\.html$/,
  },
];

for (const { kind, category, link, html } of documentPages) {
  test(
    `shows the error page when the ${kind} text is missing after opening it from the search`,
    { tag: ["@RISDEV-11107"] },
    async ({ page }) => {
      await page.route(html, (route) =>
        route.fulfill({ status: 404, body: "Not found" }),
      );

      await navigate(page, `/suche?category=${category}`);
      await page.locator(link).first().click();

      await expect(
        page.getByRole("heading", { name: "Diese Seite existiert nicht" }),
      ).toBeVisible();
    },
  );
}
