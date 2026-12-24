package com.portfolioguard.api.snaptrade;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.client.*;
import reactor.netty.http.client.HttpClient;

@Component
public class SnapTradeClient {
  private final WebClient client;
  private final String id, secret;

  @org.springframework.beans.factory.annotation.Autowired
  public SnapTradeClient(
      @Value("${snaptrade.client-id}") String id,
      @Value("${snaptrade.client-secret}") String secret) {
    this.id = id;
    this.secret = secret;
    client =
        WebClient.builder()
            .baseUrl("https://api.snaptrade.com")
            .clientConnector(
                new ReactorClientHttpConnector(
                    HttpClient.create()
                        .option(io.netty.channel.ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000)
                        .responseTimeout(Duration.ofSeconds(15))))
            .codecs(c -> c.defaultCodecs().maxInMemorySize(4 * 1024 * 1024))
            .build();
  }

  SnapTradeClient(WebClient client) {
    this.client = client;
    this.id = "test-id";
    this.secret = "test-secret";
  }

  public boolean configured() {
    return !id.isBlank() && !secret.isBlank();
  }

  public JsonNode token(MultiValueMap<String, String> body) {
    return client
        .post()
        .uri("/oauth/token/")
        .headers(h -> h.setBasicAuth(id, secret))
        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
        .bodyValue(body)
        .retrieve()
        .bodyToMono(JsonNode.class)
        .block(Duration.ofSeconds(20));
  }

  public JsonNode get(String path, String token) {
    return client
        .get()
        .uri(path)
        .headers(h -> h.setBearerAuth(token))
        .retrieve()
        .bodyToMono(JsonNode.class)
        .retryWhen(
            reactor.util.retry.Retry.backoff(1, Duration.ofMillis(300))
                .maxBackoff(Duration.ofSeconds(2))
                .jitter(0.5)
                .filter(
                    e ->
                        e instanceof WebClientResponseException x
                            && java.util.Set.of(502, 503, 504).contains(x.getStatusCode().value()))
                .onRetryExhaustedThrow((spec, signal) -> signal.failure()))
        .block(Duration.ofSeconds(20));
  }

  public void revoke(String token) {
    var b = new org.springframework.util.LinkedMultiValueMap<String, String>();
    b.add("token", token);
    b.add("token_type_hint", "refresh_token");
    client
        .post()
        .uri("/oauth/revoke_token/")
        .headers(h -> h.setBasicAuth(id, secret))
        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
        .bodyValue(b)
        .retrieve()
        .toBodilessEntity()
        .block(Duration.ofSeconds(20));
  }
}
