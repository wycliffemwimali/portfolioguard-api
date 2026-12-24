package com.portfolioguard.api.portfolio;

import com.fasterxml.jackson.databind.JsonNode;
import com.portfolioguard.api.auth.OAuthController;
import com.portfolioguard.api.risk.RiskEngine;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
public class PortfolioController {
  private final OAuthController oauth;
  private final RiskEngine risk;

  public PortfolioController(OAuthController oauth, RiskEngine risk) {
    this.oauth = oauth;
    this.risk = risk;
  }

  @GetMapping("/api/portfolio")
  public Map<String, Object> portfolio(
      @RequestParam(defaultValue = "false") boolean demo,
      @RequestParam(defaultValue = "25") @DecimalMin("1") @DecimalMax("100") BigDecimal asset,
      @RequestParam(defaultValue = "70") @DecimalMin("1") @DecimalMax("100") BigDecimal top,
      @RequestParam(defaultValue = "80") @DecimalMin("1") @DecimalMax("100") BigDecimal account,
      HttpSession s) {
    Portfolio p = demo ? demo() : live(s);
    return Map.of("portfolio", p, "analysis", risk.analyze(p, asset, top, account));
  }

  private Portfolio live(HttpSession s) {
    synchronized (s) {
      if (s.getAttribute("tokens") == null)
        throw new org.springframework.web.server.ResponseStatusException(
            org.springframework.http.HttpStatus.UNAUTHORIZED);
      var cached = (Portfolio) s.getAttribute("portfolio");
      if (cached != null && cached.retrievedAt().isAfter(Instant.now().minusSeconds(30)))
        return cached;
      var accounts = new ArrayList<Portfolio.Account>();
      var holdings = new ArrayList<Portfolio.Holding>();
      var warnings = new ArrayList<String>();
      var connectionHealth = new HashMap<String, String>();
      try {
        for (var c : oauth.read(s, "/authorizations")) {
          connectionHealth.put(
              c.path("id").asText(),
              c.hasNonNull("disabled")
                  ? (c.path("disabled").asBoolean() ? "needs_attention" : "connected")
                  : "unknown");
        }
      } catch (Exception e) {
        if (e instanceof org.springframework.web.server.ResponseStatusException x
            && x.getStatusCode().value() == 401) throw x;
        warnings.add("Connection health unavailable");
      }
      for (var a : oauth.read(s, "/accounts/all").path("results")) {
        if (!a.path("kind").asText().equals("investment")) continue;
        String id = a.path("id").asText();
        UUID.fromString(id);
        String name = a.path("display_name").asText("Investment account");
        var cash = new TreeMap<String, BigDecimal>();
        JsonNode balance = null;
        try {
          balance = oauth.read(s, "/accounts/" + id + "/balances/v2");
          for (var c : balance.path("cash")) {
            var amount = decimal(c, "amount");
            if (amount != null) cash.put(c.path("currency").asText(), amount);
          }
        } catch (Exception e) {
          if (e instanceof org.springframework.web.server.ResponseStatusException x
              && x.getStatusCode().value() == 401) throw x;
          warnings.add(name + ": balances unavailable");
        }
        var net = balance == null ? a.path("net_value") : balance.path("net_value");
        accounts.add(
            new Portfolio.Account(
                id,
                name,
                connectionHealth.getOrDefault(a.path("connection_id").asText(), "unknown"),
                net.path("currency").asText(null),
                decimal(net, "amount"),
                cash,
                balance == null
                    ? null
                    : balance.path("data_freshness").path("as_of").asText(null)));
        try {
          for (var p : oauth.read(s, "/accounts/" + id + "/positions/all").path("results")) {
            var i = p.path("instrument");
            String kind = i.path("kind").asText();
            var quantity = decimal(p, "units");
            var price = decimal(p, "price");
            var cost = decimal(p, "cost_basis");
            boolean supported =
                Set.of(
                        "stock",
                        "preferred_stock",
                        "adr",
                        "etf",
                        "mutualfund",
                        "cef",
                        "crypto",
                        "other")
                    .contains(kind);
            var value =
                supported && quantity != null && price != null ? quantity.multiply(price) : null;
            var gain =
                value != null && cost != null ? value.subtract(quantity.multiply(cost)) : null;
            holdings.add(
                new Portfolio.Holding(
                    i.path("id").asText(id + ":" + i.path("symbol").asText()),
                    i.path("symbol").asText("Unknown"),
                    i.path("description").asText(""),
                    name,
                    id,
                    kind,
                    p.path("currency").asText(null),
                    quantity,
                    price,
                    cost,
                    value,
                    gain,
                    p.path("cash_equivalent").asBoolean()));
          }
        } catch (Exception e) {
          if (e instanceof org.springframework.web.server.ResponseStatusException x
              && x.getStatusCode().value() == 401) throw x;
          warnings.add(name + ": positions unavailable");
        }
      }
      var result = new Portfolio(false, Instant.now(), accounts, holdings, warnings);
      s.setAttribute("portfolio", result);
      return result;
    }
  }

  static BigDecimal decimal(JsonNode node, String field) {
    var v = node.get(field);
    return v == null || v.isNull() ? null : new BigDecimal(v.asText());
  }

  public static Portfolio demo() {
    var now = Instant.now();
    var accounts =
        List.of(
            new Portfolio.Account(
                "demo-1",
                "Northstar · Individual",
                "active",
                "USD",
                new BigDecimal("84500"),
                Map.of("USD", new BigDecimal("5000")),
                now.minusSeconds(3600).toString()),
            new Portfolio.Account(
                "demo-2",
                "Summit · Retirement",
                "active",
                "USD",
                new BigDecimal("26000"),
                Map.of("USD", new BigDecimal("2000")),
                now.minusSeconds(7200).toString()),
            new Portfolio.Account(
                "demo-3",
                "Maple · Investing",
                "needs_attention",
                "CAD",
                new BigDecimal("15000"),
                Map.of("CAD", new BigDecimal("3000")),
                now.minusSeconds(172800).toString()));
    var h =
        List.of(
            holding(
                "NVDA", "NVIDIA", "Northstar · Individual", "stock", "USD", "200", "185", "125"),
            holding(
                "VTI",
                "Total US Stock Market ETF",
                "Northstar · Individual",
                "etf",
                "USD",
                "100",
                "280",
                "245"),
            holding("AAPL", "Apple", "Northstar · Individual", "stock", "USD", "50", "220", "175"),
            holding(
                "BND",
                "Total Bond Market ETF",
                "Northstar · Individual",
                "etf",
                "USD",
                "50",
                "70",
                "73"),
            holding(
                "VTI",
                "Total US Stock Market ETF",
                "Summit · Retirement",
                "etf",
                "USD",
                "50",
                "280",
                "240"),
            holding("MSFT", "Microsoft", "Summit · Retirement", "stock", "USD", "20", "500", "410"),
            holding(
                "XIC",
                "Canadian Equity ETF",
                "Maple · Investing",
                "etf",
                "CAD",
                "300",
                "40",
                "35"));
    return new Portfolio(
        true,
        now,
        accounts,
        h,
        List.of("Synthetic demonstration. No brokerage connection has been verified."));
  }

  private static Portfolio.Holding holding(
      String symbol,
      String name,
      String account,
      String kind,
      String currency,
      String units,
      String price,
      String cost) {
    var u = new BigDecimal(units);
    var p = new BigDecimal(price);
    var c = new BigDecimal(cost);
    return new Portfolio.Holding(
        symbol,
        symbol,
        name,
        account,
        account.startsWith("Northstar") ? "demo-1" : account.startsWith("Summit") ? "demo-2" : "demo-3",
        kind,
        currency,
        u,
        p,
        c,
        u.multiply(p),
        u.multiply(p.subtract(c)),
        false);
  }
}
