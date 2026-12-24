package com.portfolioguard.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.portfolioguard.api.auth.OAuthController;
import com.portfolioguard.api.config.SecurityConfig;
import com.portfolioguard.api.snaptrade.SnapTradeClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
    excludeAutoConfiguration =
        org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration
            .class,
    value = OAuthController.class,
    properties = {
      "snaptrade.client-id=test",
      "snaptrade.redirect-uri=http://localhost/callback",
      "app.frontend=http://localhost:5173"
    })
@Import(SecurityConfig.class)
class SecurityTests {
  @Autowired MockMvc mvc;
  @MockitoBean SnapTradeClient client;

  @Test
  void mutationRequiresCsrf() throws Exception {
    mvc.perform(post("/api/auth/logout")).andExpect(status().isForbidden());
    mvc.perform(post("/api/auth/logout").with(csrf())).andExpect(status().isOk());
  }

  @Test
  void credentialsAreNotInSessionResponse() throws Exception {
    mvc.perform(get("/api/auth/session"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.connected").value(false))
        .andExpect(jsonPath("$.tokens").doesNotExist());
  }

  @Test
  void callbackWithoutSessionFails() throws Exception {
    mvc.perform(
            get("/api/auth/snaptrade/callback").param("state", "unbound").param("code", "not-real"))
        .andExpect(status().isBadRequest());
  }
}
