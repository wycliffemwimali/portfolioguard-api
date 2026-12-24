import { test, expect } from "@playwright/test";
test("public demo, filtering, currencies, risk and responsive navigation", async ({
  page,
}, info) => {
  await page.goto("/");
  await expect(
    page.getByRole("heading", { name: "More accounts. Less uncertainty." }),
  ).toBeVisible();
  await page.getByRole("link", { name: "Explore Demo", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "Portfolio overview" }),
  ).toBeVisible();
  await expect(page.getByText("$110,500.00", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Holdings", exact: true }).click();
  await page.getByRole("textbox", { name: "Search holdings" }).fill("NVDA");
  await expect(page.locator("tbody tr")).toHaveCount(1);
  await page.getByRole("textbox", { name: "Search holdings" }).fill("");
  await page.getByLabel("Currency", { exact: false }).selectOption("CAD");
  await expect(page.locator("tbody tr")).toHaveCount(1);
  await expect(page.locator("tbody")).toContainText("XIC");
  await page
    .getByRole("button", { name: "Risk Analysis", exact: true })
    .click();
  await expect(
    page.getByRole("heading", { name: "Understand your exposure" }),
  ).toBeVisible();
  await page.getByRole("button", { name: "Overview", exact: true }).click();
  await page.getByLabel("Currency", { exact: false }).selectOption("USD");
  await expect(page.locator(".recharts-pie-sector").first()).toBeVisible();
  await page.screenshot({
    path: `../docs/screenshots/dashboard-${info.project.name}.png`,
    fullPage: true,
  });
});
test("live workspace does not show synthetic data", async ({ page }) => {
  await page.goto("/app");
  await expect(
    page.getByRole("heading", { name: "Let’s get you connected" }),
  ).toBeVisible();
  await expect(page.getByText("DEMO WORKSPACE")).toHaveCount(0);
});

test("allocation order, account identity, refresh, settings and dark theme", async ({
  page,
}, info) => {
  await page.goto("/app?demo=true");
  await expect(page.locator(".legend > div").first()).toContainText("VTI");
  const weights = await page.locator(".legend strong").allTextContents();
  const values = weights.map((v) => Number(v.replace("%", "")));
  expect(values).toEqual([...values].sort((a, b) => b - a));
  await page
    .getByRole("combobox", { name: "Filter account" })
    .selectOption("demo-2");
  await expect(page.locator("tbody tr")).toHaveCount(2);
  await page.getByRole("button", { name: "Refresh data" }).click();
  await expect(
    page.getByRole("button", { name: "Refresh data" }),
  ).toBeEnabled();
  await page.getByRole("button", { name: "Connections", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "Brokerage accounts" }),
  ).toBeVisible();
  await page.getByRole("button", { name: "Settings", exact: true }).click();
  await page.getByRole("spinbutton").fill("40");
  await expect(page.getByRole("spinbutton")).toHaveValue("40");
  await page.getByRole("button", { name: "Toggle theme" }).click();
  await expect(page.locator(".theme")).toHaveClass("theme dark");
  await page.getByRole("button", { name: "Overview", exact: true }).click();
  await expect(page.locator(".legend").first()).toBeVisible();
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= window.innerWidth,
    ),
  ).toBe(true);
  await page.screenshot({
    path: `../docs/screenshots/dashboard-dark-${info.project.name}.png`,
    fullPage: true,
  });
});
