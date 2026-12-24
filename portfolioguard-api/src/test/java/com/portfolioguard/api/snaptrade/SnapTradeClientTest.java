package com.portfolioguard.api.snaptrade;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.*;

import com.github.tomakehurst.wiremock.WireMockServer;
import java.time.Duration;
import org.junit.jupiter.api.*;
import org.springframework.web.reactive.function.client.*;

class SnapTradeClientTest {
  WireMockServer server;
  SnapTradeClient client;

  @BeforeEach
  void setup() {
    server = new WireMockServer(0);
    server.start();
    client =
        new SnapTradeClient(
            WebClient.builder()
                .baseUrl(server.baseUrl())
                .clientConnector(
                    new org.springframework.http.client.reactive.ReactorClientHttpConnector(
                        reactor.netty.http.client.HttpClient.create()
                            .responseTimeout(Duration.ofSeconds(2))))
                .build());
  }

  @AfterEach
  void stop() {
    server.stop();
  }

  @Test
  void readUsesOnlyBearerAndCanonicalPath() {
    server.stubFor(get(urlEqualTo("/accounts/all")).willReturn(okJson("{\"results\":[]}")));
    assertTrue(client.get("/accounts/all", "token").path("results").isArray());
    server.verify(
        getRequestedFor(urlEqualTo("/accounts/all"))
            .withHeader("Authorization", equalTo("Bearer token")));
  }

  @Test
  void rateLimitIsNotRetried() {
    server.stubFor(
        get(anyUrl()).willReturn(aResponse().withStatus(429).withHeader("Retry-After", "37")));
    var ex =
        assertThrows(WebClientResponseException.class, () -> client.get("/accounts/all", "token"));
    assertEquals("37", ex.getHeaders().getFirst("Retry-After"));
    server.verify(1, getRequestedFor(anyUrl()));
  }

  @Test
  void upstreamTimeoutIsBounded() {
    server.stubFor(get(anyUrl()).willReturn(okJson("{}").withFixedDelay(4000)));
    assertThrows(WebClientRequestException.class, () -> client.get("/accounts/all", "token"));
  }
}
