package com.portfolioguard.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.portfolioguard.api.config.SpaController;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SpaRoutingTests {
  @Test
  void forwardsOnlyWorkspaceRoutes() throws Exception {
    var mvc = MockMvcBuilders.standaloneSetup(new SpaController()).build();
    mvc.perform(get("/app")).andExpect(forwardedUrl("/index.html"));
    mvc.perform(get("/app/holdings")).andExpect(forwardedUrl("/index.html"));
    mvc.perform(get("/api/missing")).andExpect(status().isNotFound());
    mvc.perform(get("/api/auth/snaptrade/callback")).andExpect(status().isNotFound());
    mvc.perform(get("/actuator/health")).andExpect(status().isNotFound());
  }
}
