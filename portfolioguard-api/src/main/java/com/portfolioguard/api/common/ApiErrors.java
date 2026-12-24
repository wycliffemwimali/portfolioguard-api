package com.portfolioguard.api.common;

import java.util.Map;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiErrors {
  @ExceptionHandler(ResponseStatusException.class)
  ResponseEntity<?> status(ResponseStatusException e) {
    return ResponseEntity.status(e.getStatusCode())
        .body(
            Map.of(
                "message",
                e.getReason() == null ? "Request could not be completed" : e.getReason()));
  }

  @ExceptionHandler(WebClientResponseException.class)
  ResponseEntity<?> upstream(WebClientResponseException e) {
    int code = e.getStatusCode().value();
    return ResponseEntity.status(code == 401 ? 401 : code == 429 ? 429 : 502)
        .header(
            "Retry-After",
            code == 429
                ? (e.getHeaders().getFirst("Retry-After") == null
                    ? "60"
                    : e.getHeaders().getFirst("Retry-After"))
                : "0")
        .body(
            Map.of(
                "message",
                code == 401
                    ? "Reconnect SnapTrade to continue"
                    : code == 429
                        ? "Provider rate limit reached. Wait before refreshing."
                        : "SnapTrade is temporarily unavailable. Please retry later."));
  }

  @ExceptionHandler(jakarta.validation.ConstraintViolationException.class)
  ResponseEntity<?> validation(Exception e) {
    return ResponseEntity.badRequest()
        .body(Map.of("message", "Thresholds must be between 1 and 100"));
  }

  @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
  ResponseEntity<?> notFound(Exception e) {
    return ResponseEntity.status(404).body(Map.of("message", "Resource not found"));
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<?> other(Exception e) {
    return ResponseEntity.status(503)
        .body(Map.of("message", "Temporarily unavailable. Please retry later."));
  }
}
