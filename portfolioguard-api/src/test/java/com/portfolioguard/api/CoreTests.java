package com.portfolioguard.api;

import static org.junit.jupiter.api.Assertions.*;

import com.portfolioguard.api.auth.OAuthAttempt;
import com.portfolioguard.api.portfolio.*;
import com.portfolioguard.api.risk.*;
import java.math.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class CoreTests {
  @Test
  void excludesShortsCashAndUnknownCurrencyWithoutInventingTotals() {
    var h = new ArrayList<Portfolio.Holding>();
    for (var value : List.of("0", "-25", "100")) {
      h.add(labelledHolding("asset-" + value, "account", value));
    }
    h.add(new Portfolio.Holding("cash", "CASH", "Cash", "Account", "account", "stock",
        "USD", BigDecimal.ONE, BigDecimal.TEN, null, BigDecimal.TEN, null, true));
    h.add(new Portfolio.Holding("unknown", "UNK", "Unknown", "Account", "account", "stock",
        null, BigDecimal.ONE, BigDecimal.TEN, null, BigDecimal.TEN, null, false));
    var result = new RiskEngine().analyze(
        new Portfolio(false, Instant.now(), List.of(), h, List.of()),
        BigDecimal.TEN, BigDecimal.TEN, BigDecimal.TEN);
    assertEquals(new BigDecimal("100"), result.invested().get("USD"));
    assertEquals(new BigDecimal("100.00"), result.weights().get("USD:asset-100"));
    assertFalse(result.weights().containsKey("USD:cash"));
    assertFalse(result.weights().containsKey("USD:asset--25"));
    assertEquals(2, result.findings().stream().filter(f -> f.title().equals("Incomplete coverage")).count());
  }

  @Test
  void riskExplanationsUseLabelsWhileCalculationsKeepDistinctProviderIds() {
    var holdings =
        List.of(
            labelledHolding("asset-id-a", "account-id-a", "40"),
            labelledHolding("asset-id-a", "account-id-b", "20"),
            labelledHolding("asset-id-b", "account-id-a", "40"));
    var result =
        new RiskEngine()
            .analyze(
                new Portfolio(false, Instant.now(), List.of(), holdings, List.of()),
                new BigDecimal("25"),
                new BigDecimal("70"),
                new BigDecimal("70"));

    assertEquals(new BigDecimal("60.00"), result.weights().get("USD:asset-id-a"));
    assertEquals(new BigDecimal("40.00"), result.weights().get("USD:asset-id-b"));
    assertEquals(
        2,
        result.findings().stream()
            .filter(f -> f.title().equals("Single-asset concentration"))
            .count());
    assertTrue(
        result.findings().stream()
            .anyMatch(
                f ->
                    f.title().equals("Account concentration")
                        && f.explanation().startsWith("Brokerage (USD)")));
    assertTrue(
        result.findings().stream()
            .anyMatch(
                f ->
                    f.title().equals("Overlapping holdings")
                        && f.explanation().startsWith("SAME · Sample asset (USD)")));
    assertTrue(
        result.findings().stream()
            .noneMatch(
                f ->
                    f.explanation().contains("asset-id-")
                        || f.explanation().contains("account-id-")));
  }

  private static Portfolio.Holding labelledHolding(String assetId, String accountId, String value) {
    return new Portfolio.Holding(
        assetId,
        "SAME",
        "Sample asset",
        "Brokerage",
        accountId,
        "stock",
        "USD",
        BigDecimal.ONE,
        new BigDecimal(value),
        null,
        new BigDecimal(value),
        null,
        false);
  }

  @Test
  void stateAndExpiry() {
    var a = OAuthAttempt.create();
    assertTrue(a.matches(a.state(), Instant.now()));
    assertFalse(a.matches(null, Instant.now()));
    assertFalse(a.matches("wrong", Instant.now()));
    assertFalse(a.matches(a.state(), a.expires()));
    assertEquals(43, a.challenge().length());
    assertNotEquals(a.state(), OAuthAttempt.create().state());
  }

  @Test
  void exactDecimalMath() {
    assertEquals(
        new BigDecimal("33.33"), RiskEngine.percent(new BigDecimal("0.1"), new BigDecimal("0.3")));
    assertEquals(BigDecimal.ZERO, RiskEngine.percent(BigDecimal.ONE, BigDecimal.ZERO));
  }

  @Test
  void demoSeparatesCurrenciesAndCombinesAssets() {
    var result =
        new RiskEngine()
            .analyze(
                PortfolioController.demo(),
                new BigDecimal("25"),
                new BigDecimal("70"),
                new BigDecimal("80"));
    assertEquals(new BigDecimal("103500"), result.invested().get("USD"));
    assertEquals(new BigDecimal("12000"), result.invested().get("CAD"));
    assertTrue(result.findings().stream().anyMatch(f -> f.title().equals("Overlapping holdings")));
  }

  @Test
  void emptyPortfolio() {
    assertTrue(
        new RiskEngine()
            .analyze(
                new Portfolio(false, Instant.now(), List.of(), List.of(), List.of()),
                BigDecimal.TEN,
                BigDecimal.TEN,
                BigDecimal.TEN)
            .findings()
            .isEmpty());
  }

  @Test
  void thresholdBoundaryDoesNotFlagAndMissingValuesStayMissing() {
    var h =
        new Portfolio.Holding(
            "asset",
            "A",
            "Asset",
            "Account",
            "id",
            "stock",
            "USD",
            BigDecimal.ONE,
            BigDecimal.ONE,
            null,
            BigDecimal.ONE,
            null,
            false);
    var unknown =
        new Portfolio.Holding(
            "missing", "M", "Missing", "Account", "id", "stock", "USD", null, null, null, null,
            null, false);
    var p = new Portfolio(false, Instant.now(), List.of(), List.of(h, unknown), List.of());
    var result =
        new RiskEngine()
            .analyze(p, new BigDecimal("100"), new BigDecimal("100"), new BigDecimal("100"));
    assertEquals(BigDecimal.ONE, result.invested().get("USD"));
    assertFalse(
        result.findings().stream().anyMatch(f -> f.title().equals("Single-asset concentration")));
    assertTrue(result.findings().stream().anyMatch(f -> f.title().equals("Incomplete coverage")));
  }
}
