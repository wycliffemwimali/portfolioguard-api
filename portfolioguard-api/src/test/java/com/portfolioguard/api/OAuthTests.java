package com.portfolioguard.api;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.portfolioguard.api.auth.*;
import com.portfolioguard.api.snaptrade.*;
import java.time.Instant;
import org.junit.jupiter.api.*;
import org.springframework.mock.web.*;
import org.springframework.web.server.ResponseStatusException;

class OAuthTests {
  SnapTradeClient api = mock(SnapTradeClient.class);
  OAuthController controller =
      new OAuthController(api, "id", "http://localhost/callback", "http://localhost:5173");

  @Test
  void repeatedUnauthorizedClearsSessionAndCachedPortfolio() throws Exception {
    var s = new MockHttpSession();
    var tokens = new com.fasterxml.jackson.databind.ObjectMapper().readTree(
        "{\"access_token\":\"old\",\"refresh_token\":\"refresh\",\"expires_in\":3600}");
    s.setAttribute("tokens", tokens);
    s.setAttribute("expires", Instant.now().plusSeconds(3600));
    s.setAttribute("portfolio", "private data");
    when(api.token(any())).thenReturn(tokens);
    when(api.get(anyString(), anyString())).thenThrow(
        org.springframework.web.reactive.function.client.WebClientResponseException.create(
            401, "Unauthorized", org.springframework.http.HttpHeaders.EMPTY, new byte[0], null));
    var error = assertThrows(ResponseStatusException.class, () -> controller.read(s, "/accounts/all"));
    assertEquals(401, error.getStatusCode().value());
    assertNull(s.getAttribute("tokens"));
    assertNull(s.getAttribute("portfolio"));
    verify(api, times(1)).token(any());
  }

  @Test
  void callbackConsumesStateEvenOnDenial() throws Exception {
    var req = new MockHttpServletRequest();
    var a = OAuthAttempt.create();
    req.getSession().setAttribute("attempt", a);
    var res = new MockHttpServletResponse();
    controller.callback(a.state(), null, "access_denied", null, req, res);
    assertEquals("http://localhost:5173/?auth=denied", res.getRedirectedUrl());
    assertThrows(
        ResponseStatusException.class,
        () -> controller.callback(a.state(), "code", null, null, req, res));
    verifyNoInteractions(api);
  }

  @Test
  void missingOrMismatchedStateNeverExchanges() {
    var req = new MockHttpServletRequest();
    req.getSession().setAttribute("attempt", OAuthAttempt.create());
    assertThrows(
        ResponseStatusException.class,
        () -> controller.callback("wrong", "code", null, null, req, new MockHttpServletResponse()));
    verifyNoInteractions(api);
  }

  @Test
  void expiredStateNeverExchanges() {
    var req = new MockHttpServletRequest();
    req.getSession().setAttribute("attempt", new OAuthAttempt("s", "v", Instant.EPOCH));
    assertThrows(
        ResponseStatusException.class,
        () -> controller.callback("s", "code", null, null, req, new MockHttpServletResponse()));
    verifyNoInteractions(api);
  }

  @Test
  void otherSessionCannotReadCredentials() {
    assertThrows(
        ResponseStatusException.class,
        () -> controller.read(new MockHttpSession(), "/accounts/all"));
    verifyNoInteractions(api);
  }

  @Test
  void successfulCallbackRotatesAndStoresOnlyOnServer() throws Exception {
    var req = new MockHttpServletRequest();
    var a = OAuthAttempt.create();
    var old = req.getSession().getId();
    req.getSession().setAttribute("portfolio", "previous grant data");
    req.getSession().setAttribute("attempt", a);
    when(api.token(any()))
        .thenReturn(
            new com.fasterxml.jackson.databind.ObjectMapper()
                .readTree(
                    "{\"access_token\":\"test-token\",\"refresh_token\":\"refresh\",\"expires_in\":3600}"));
    var res = new MockHttpServletResponse();
    controller.callback(a.state(), "code", null, null, req, res);
    assertNotEquals(old, req.getSession().getId());
    assertNull(req.getSession().getAttribute("portfolio"));
    assertFalse(res.getContentAsString().contains("test-token"));
    assertEquals("http://localhost:5173/app", res.getRedirectedUrl());
  }

  @Test
  void expiredTokenRefreshesOnce() throws Exception {
    var s = new MockHttpSession();
    var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
    s.setAttribute(
        "tokens", mapper.readTree("{\"access_token\":\"old\",\"refresh_token\":\"refresh\"}"));
    s.setAttribute("expires", Instant.EPOCH);
    when(api.token(any()))
        .thenReturn(
            mapper.readTree(
                "{\"access_token\":\"new\",\"refresh_token\":\"rotated\",\"expires_in\":3600}"));
    when(api.get("/accounts/all", "new")).thenReturn(mapper.readTree("{\"results\":[]}"));
    controller.read(s, "/accounts/all");
    controller.read(s, "/accounts/all");
    verify(api, times(1)).token(any());
  }
}
