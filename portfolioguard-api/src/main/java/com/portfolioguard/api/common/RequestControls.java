package com.portfolioguard.api.common;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RequestControls extends OncePerRequestFilter {
  private record Window(long minute, int count) {}

  private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    String id = UUID.randomUUID().toString();
    res.setHeader("X-Request-ID", id);
    res.setHeader("Cache-Control", "no-store");
    res.setHeader("Referrer-Policy", "no-referrer");
    if (req.getRequestURI().startsWith("/api/")) {
      long minute = System.currentTimeMillis() / 60000;
      if (windows.size() > 10000) windows.entrySet().removeIf(e -> e.getValue().minute() < minute);
      String key = req.getRemoteAddr();
      if (windows.size() >= 10000 && !windows.containsKey(key)) {
        res.setStatus(429);
        res.setHeader("Retry-After", "60");
        return;
      }
      Window value =
          windows.compute(
              key,
              (k, v) ->
                  v == null || v.minute() != minute
                      ? new Window(minute, 1)
                      : new Window(minute, v.count() + 1));
      if (value.count() > 120) {
        res.setStatus(429);
        res.setHeader("Retry-After", "60");
        res.setContentType("application/json");
        res.getWriter().write("{\"message\":\"Too many requests. Try again in a minute.\"}");
        return;
      }
    }
    try (var ignored = org.slf4j.MDC.putCloseable("requestId", id)) {
      chain.doFilter(req, res);
    }
  }
}
