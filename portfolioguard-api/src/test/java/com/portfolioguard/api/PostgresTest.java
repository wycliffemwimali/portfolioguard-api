package com.portfolioguard.api;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.*;

@Testcontainers
class PostgresTest {
  @Container static PostgreSQLContainer<?> db = new PostgreSQLContainer<>("postgres:17-alpine");

  @Test
  void migrationIsRepeatable() {
    var flyway =
        org.flywaydb.core.Flyway.configure()
            .dataSource(db.getJdbcUrl(), db.getUsername(), db.getPassword())
            .load();
    assertEquals(1, flyway.migrate().migrationsExecuted);
    assertEquals(0, flyway.migrate().migrationsExecuted);
    assertTrue(flyway.validateWithResult().validationSuccessful);
  }
}
