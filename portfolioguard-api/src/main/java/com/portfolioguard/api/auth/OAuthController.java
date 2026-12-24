package com.portfolioguard.api.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.portfolioguard.api.snaptrade.SnapTradeClient;
import jakarta.servlet.http.*;
import java.time.Instant;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/api/auth")
public class OAuthController {
  private final SnapTradeClient api;
  private final String id, redirect, frontend;

  public OAuthController(
      SnapTradeClient api,
      @Value("${snaptrade.client-id}") String id,
      @Value("${snaptrade.redirect-uri}") String redirect,
      @Value("${app.frontend}") String frontend) {
    this.api = api;
    this.id = id;
    this.redirect = redirect;
    this.frontend = frontend;
  }

  @GetMapping("/csrf")
  public Map<String, String> csrf(CsrfToken token) {
    return Map.of("token", token.getToken(), "headerName", token.getHeaderName());
  }

  @GetMapping("/session")
  public Map<String, Boolean> session(HttpSession s) {
    return Map.of("connected", s.getAttribute("tokens") != null, "configured", api.configured());
  }

  @GetMapping("/snaptrade")
  public void start(HttpServletRequest req, HttpServletResponse res) throws java.io.IOException {
    if (!api.configured())
      throw new ResponseStatusException(
          HttpStatus.SERVICE_UNAVAILABLE, "OAuth app credentials are not configured");
    var a = OAuthAttempt.create();
    req.getSession().setAttribute("attempt", a);
    res.sendRedirect(
        UriComponentsBuilder.fromUriString("https://dashboard.snaptrade.com/oauth/authorize")
            .queryParam("response_type", "code")
            .queryParam("client_id", id)
            .queryParam("redirect_uri", redirect)
            .queryParam("scope", "read")
            .queryParam("state", a.state())
            .queryParam("code_challenge", a.challenge())
            .queryParam("code_challenge_method", "S256")
            .build()
            .encode()
            .toUriString());
  }

  @GetMapping("/snaptrade/callback")
  public void callback(
      @RequestParam(required = false) String state,
      @RequestParam(required = false) String code,
      @RequestParam(required = false) String error,
      @RequestParam(required = false) String iss,
      HttpServletRequest req,
      HttpServletResponse res)
      throws java.io.IOException {
    var s = req.getSession(false);
    if (s == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    synchronized (s) {
      var a = (OAuthAttempt) s.getAttribute("attempt");
      s.removeAttribute("attempt");
      if (a == null
          || !a.matches(state, Instant.now())
          || (iss != null && !iss.equals("https://api.snaptrade.com")))
        throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Invalid or expired authorization attempt");
      if (error != null || code == null || code.isBlank()) {
        res.sendRedirect(frontend + "/?auth=denied");
        return;
      }
      var body = new LinkedMultiValueMap<String, String>();
      body.add("grant_type", "authorization_code");
      body.add("code", code);
      body.add("redirect_uri", redirect);
      body.add("code_verifier", a.verifier());
      JsonNode tokens = api.token(body);
      req.changeSessionId();
      s.removeAttribute("portfolio");
      save(s, tokens);
    }
    res.sendRedirect(frontend + "/app");
  }

  private static void save(HttpSession s, JsonNode t) {
    if (!t.hasNonNull("access_token") || !t.hasNonNull("expires_in"))
      throw new ResponseStatusException(HttpStatus.BAD_GATEWAY);
    s.setAttribute("tokens", t);
    s.setAttribute("expires", Instant.now().plusSeconds(t.path("expires_in").asLong()));
  }

  public JsonNode read(HttpSession s, String path) {
    synchronized (s) {
      var t = (JsonNode) s.getAttribute("tokens");
      if (t == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
      if (Instant.now().plusSeconds(60).isAfter((Instant) s.getAttribute("expires")))
        t = refresh(s, t);
      try {
        return api.get(path, t.path("access_token").asText());
      } catch (
          org.springframework.web.reactive.function.client.WebClientResponseException.Unauthorized
              e) {
        t = refresh(s, t);
        try {
          return api.get(path, t.path("access_token").asText());
        } catch (org.springframework.web.reactive.function.client.WebClientResponseException.Unauthorized rejected) {
          s.removeAttribute("tokens");
          s.removeAttribute("portfolio");
          s.removeAttribute("expires");
          throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Reconnect SnapTrade to continue");
        }
      }
    }
  }

  private JsonNode refresh(HttpSession s, JsonNode t) {
    if (!t.hasNonNull("refresh_token")) {
      s.removeAttribute("tokens");
      s.removeAttribute("portfolio");
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
    var b = new LinkedMultiValueMap<String, String>();
    b.add("grant_type", "refresh_token");
    b.add("refresh_token", t.path("refresh_token").asText());
    try {
      var next = api.token(b);
      save(s, next);
      return next;
    } catch (org.springframework.web.reactive.function.client.WebClientResponseException e) {
      if (e.getStatusCode().value() == 400
          && e.getResponseBodyAsString().contains("invalid_grant")) {
        s.removeAttribute("tokens");
        s.removeAttribute("portfolio");
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
      }
      throw e;
    }
  }

  @PostMapping("/disconnect")
  public void disconnect(HttpSession s) {
    synchronized (s) {
      var t = (JsonNode) s.getAttribute("tokens");
      if (t != null) {
        if (!t.hasNonNull("refresh_token")) throw new ResponseStatusException(HttpStatus.CONFLICT);
        api.revoke(t.path("refresh_token").asText());
      }
      s.invalidate();
    }
  }

  @PostMapping("/logout")
  public void logout(HttpSession s) {
    s.invalidate();
  }
}
