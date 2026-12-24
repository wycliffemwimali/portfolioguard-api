package com.portfolioguard.api.risk;

import com.portfolioguard.api.portfolio.Portfolio;
import java.math.*;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class RiskEngine {
  public record Finding(String severity, String title, String explanation) {}

  public record Analysis(
      Map<String, BigDecimal> invested, List<Finding> findings, Map<String, BigDecimal> weights) {}

  public Analysis analyze(
      Portfolio p,
      BigDecimal assetThreshold,
      BigDecimal topThreshold,
      BigDecimal accountThreshold) {
    var totals = new TreeMap<String, BigDecimal>();
    var assets = new TreeMap<String, BigDecimal>();
    var accounts = new TreeMap<String, BigDecimal>();
    var assetLabels = new HashMap<String, String>();
    var accountLabels = new HashMap<String, String>();
    var seen = new HashMap<String, Set<String>>();
    var findings = new ArrayList<Finding>();
    for (var h : p.holdings()) {
      if (h.value() == null
          || h.currency() == null
          || h.currency().isBlank()
          || h.value().signum() < 0
          || h.cashEquivalent()) {
        if (!h.cashEquivalent())
          findings.add(
              new Finding(
                  "info",
                  "Incomplete coverage",
                  h.symbol()
                      + ": missing valuation/currency or short-position valuation excluded from long-only"
                      + " concentration."));
        continue;
      }
      totals.merge(h.currency(), h.value(), BigDecimal::add);
      assetLabels.putIfAbsent(
          h.currency() + ":" + h.assetId(),
          displayLabel(h.symbol(), "Unnamed asset") + " · " + displayLabel(h.name(), "Name unavailable") + " (" + h.currency() + ")");
      accountLabels.putIfAbsent(
          h.currency() + ":" + h.accountId(),
          displayLabel(h.account(), "Investment account") + " (" + h.currency() + ")");
      assets.merge(h.currency() + ":" + h.assetId(), h.value(), BigDecimal::add);
      accounts.merge(h.currency() + ":" + h.accountId(), h.value(), BigDecimal::add);
      seen.computeIfAbsent(h.currency() + ":" + h.assetId(), k -> new HashSet<>())
          .add(h.accountId());
    }
    for (var a : p.accounts())
      for (var c : a.cash().entrySet())
        if (a.currency() != null
            && a.currency().equals(c.getKey())
            && a.value() != null
            && a.value().signum() > 0)
          findings.add(
              new Finding(
                  "info",
                  "Cash allocation",
                  a.name()
                      + ": reported cash is "
                      + percent(c.getValue(), a.value())
                      + "% of reported account value in "
                      + c.getKey()
                      + ". Cash may include unsettled proceeds."));
    if (totals.size() > 1)
      findings.add(
          new Finding(
              "info",
              "Currency exposure",
              "Holdings span "
                  + String.join(", ", totals.keySet())
                  + ". Exposure percentages across currencies are unavailable without verified"
                  + " exchange rates."));
    var weights = new TreeMap<String, BigDecimal>();
    for (var currency : totals.keySet()) {
      var total = totals.get(currency);
      if (total.signum() == 0) continue;
      var values = new ArrayList<BigDecimal>();
      for (var e : assets.entrySet())
        if (e.getKey().startsWith(currency + ":")) {
          var percent = percent(e.getValue(), total);
          weights.put(e.getKey(), percent);
          values.add(e.getValue());
          if (percent.compareTo(assetThreshold) > 0)
            findings.add(
                new Finding(
                    "warning",
                    "Single-asset concentration",
                    assetLabels.get(e.getKey())
                        + " is "
                        + percent
                        + "% of valued long holdings in "
                        + currency
                        + ", above "
                        + assetThreshold
                        + "%."));
        }
      values.sort(Comparator.reverseOrder());
      var top = percent(values.stream().limit(5).reduce(BigDecimal.ZERO, BigDecimal::add), total);
      if (top.compareTo(topThreshold) > 0)
        findings.add(
            new Finding(
                "warning",
                "Top-five concentration",
                currency
                    + " top five assets represent "
                    + top
                    + "% of valued long holdings, above "
                    + topThreshold
                    + "%."));
      for (var e : accounts.entrySet())
        if (e.getKey().startsWith(currency + ":")) {
          var percent = percent(e.getValue(), total);
          if (percent.compareTo(accountThreshold) > 0)
            findings.add(
                new Finding(
                    "warning",
                    "Account concentration",
                    accountLabels.get(e.getKey())
                        + " holds "
                        + percent
                        + "% of valued long holdings, above "
                        + accountThreshold
                        + "%."));
        }
    }
    seen.forEach(
        (key, set) -> {
          if (set.size() > 1)
            findings.add(
                new Finding(
                    "info",
                    "Overlapping holdings",
                    assetLabels.get(key)
                        + " appears in "
                        + set.size()
                        + " accounts. Multiple accounts do not necessarily diversify an asset."));
        });
    for (var a : p.accounts())
      try {
        if (a.asOf() == null
            || java.time.Instant.parse(a.asOf())
                .isBefore(java.time.Instant.now().minusSeconds(86400)))
          findings.add(
              new Finding(
                  "info",
                  "Data freshness",
                  a.name() + ": source data is older than 24 hours or its age is unknown."));
      } catch (java.time.format.DateTimeParseException e) {
        findings.add(
            new Finding("info", "Data freshness", a.name() + ": source timestamp unavailable."));
      }
    return new Analysis(totals, findings, weights);
  }

  public static BigDecimal percent(BigDecimal part, BigDecimal total) {
    return total.signum() == 0
        ? BigDecimal.ZERO
        : part.multiply(new BigDecimal("100")).divide(total, 2, RoundingMode.HALF_UP);
  }

  private static String displayLabel(String value, String fallback) {
    return value == null || value.isBlank() ? fallback : value;
  }
}
