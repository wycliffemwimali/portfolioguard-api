import { describe, it, expect } from "vitest";
import { money, response } from "./api";
describe("portfolio presentation", () => {
  it("does not label unknown currencies as dollars", () =>
    expect(money(100, "Unknown")).toBe("Unavailable"));
  it("does not display nonfinite amounts", () =>
    expect(money(Number.NaN)).toBe("Unavailable"));
  it("does not invent missing values", () =>
    expect(money(null)).toBe("Unavailable"));
  it("formats currencies separately", () =>
    expect(money(12000, "CAD")).toContain("12,000"));
  it("rejects malformed upstream payloads", () =>
    expect(response.safeParse({}).success).toBe(false));
});
