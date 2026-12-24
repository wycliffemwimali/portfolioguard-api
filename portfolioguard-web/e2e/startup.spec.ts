import { test, expect } from "@playwright/test";

test("landing page starts without JavaScript errors", async ({ page }) => {
  const errors: string[] = [];
  page.on("pageerror", (error) => errors.push(error.message));
  await page.goto("/");
  await expect(
    page.getByRole("heading", { name: "More accounts. Less uncertainty." }),
  ).toBeVisible();
  await expect(page.locator("#startup-message")).toHaveCount(0);
  expect(errors).toEqual([]);
});

test("failed application download displays recovery instructions", async ({
  page,
}) => {
  await page.route("**/src/main.tsx", (route) => route.abort("failed"));
  await page.goto("/");
  await expect(page.getByRole("alert")).toContainText(
    "PortfolioGuard could not load",
  );
  await expect(
    page.getByRole("link", { name: "Reload PortfolioGuard" }),
  ).toBeVisible();
});

test("disabled JavaScript displays an explanation", async ({ browser }) => {
  const context = await browser.newContext({ javaScriptEnabled: false });
  const page = await context.newPage();
  await page.goto(process.env.E2E_BASE_URL || "http://localhost:5173/");
  await expect(
    page.getByText("JavaScript is required.", { exact: false }),
  ).toBeVisible();
  await context.close();
});
