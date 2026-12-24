package com.portfolioguard.api.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {
  @GetMapping({"/app", "/app/{*path}"})
  public String app() {
    return "forward:/index.html";
  }
}
