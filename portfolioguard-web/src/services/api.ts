import { z } from "zod";
const decimal = z.number().nullable();
const holding = z.object({
  assetId: z.string(),
  symbol: z.string(),
  name: z.string(),
  account: z.string(),
  accountId: z.string(),
  kind: z.string(),
  currency: z.string().nullable(),
  quantity: decimal,
  price: decimal,
  costBasis: decimal,
  value: decimal,
  gain: decimal,
  cashEquivalent: z.boolean(),
});
export const response = z.object({
  portfolio: z.object({
    demo: z.boolean(),
    retrievedAt: z.string(),
    accounts: z.array(
      z.object({
        id: z.string(),
        name: z.string(),
        status: z.string(),
        currency: z.string().nullable(),
        value: decimal,
        cash: z.record(z.string(), z.number()),
        asOf: z.string().nullable(),
      }),
    ),
    holdings: z.array(holding),
    warnings: z.array(z.string()),
  }),
  analysis: z.object({
    invested: z.record(z.string(), z.number()),
    weights: z.record(z.string(), z.number()),
    findings: z.array(
      z.object({
        severity: z.string(),
        title: z.string(),
        explanation: z.string(),
      }),
    ),
  }),
});
export type PortfolioResponse = z.infer<typeof response>;
export async function getPortfolio(demo: boolean, asset: number) {
  const r = await fetch(`/api/portfolio?demo=${demo}&asset=${asset}`);
  if (!r.ok)
    throw new Error(
      r.status === 401
        ? "Connect your SnapTrade account to see your portfolio."
        : ((await r.json()).message ??
          "Unable to load portfolio. Please retry."),
    );
  return response.parse(await r.json());
}
export async function mutate(path: string) {
  const csrf = await fetch("/api/auth/csrf").then((r) => r.json());
  const r = await fetch(path, {
    method: "POST",
    headers: { [csrf.headerName]: csrf.token },
  });
  if (!r.ok)
    throw new Error(
      "Request failed. Please retry; your connection has not been reported as removed.",
    );
}
export function money(value: number | null, currency = "USD") {
  return value === null ||
    !Number.isFinite(value) ||
    !/^[A-Z]{3}$/.test(currency)
    ? "Unavailable"
    : new Intl.NumberFormat("en-US", {
        style: "currency",
        currency,
        maximumFractionDigits: 2,
      }).format(value);
}
