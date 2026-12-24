package com.portfolioguard.api.portfolio;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

public record Portfolio(
    boolean demo,
    Instant retrievedAt,
    List<Account> accounts,
    List<Holding> holdings,
    List<String> warnings) {
  public record Account(
      String id,
      String name,
      String status,
      String currency,
      BigDecimal value,
      Map<String, BigDecimal> cash,
      String asOf) {}

  public record Holding(
      String assetId,
      String symbol,
      String name,
      String account,
      String accountId,
      String kind,
      String currency,
      BigDecimal quantity,
      BigDecimal price,
      BigDecimal costBasis,
      BigDecimal value,
      BigDecimal gain,
      boolean cashEquivalent) {}
}
