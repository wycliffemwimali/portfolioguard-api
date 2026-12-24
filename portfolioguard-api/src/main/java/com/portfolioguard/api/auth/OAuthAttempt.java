package com.portfolioguard.api.auth;

import java.security.*;
import java.time.Instant;
import java.util.Base64;

public record OAuthAttempt(String state, String verifier, Instant expires) {
  public static OAuthAttempt create() {
    return new OAuthAttempt(random(), random(), Instant.now().plusSeconds(600));
  }

  private static String random() {
    byte[] b = new byte[32];
    new SecureRandom().nextBytes(b);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
  }

  public String challenge() {
    try {
      return Base64.getUrlEncoder()
          .withoutPadding()
          .encodeToString(
              MessageDigest.getInstance("SHA-256")
                  .digest(verifier.getBytes(java.nio.charset.StandardCharsets.US_ASCII)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }

  public boolean matches(String value, Instant now) {
    return value != null
        && now.isBefore(expires)
        && MessageDigest.isEqual(
            state.getBytes(java.nio.charset.StandardCharsets.UTF_8),
            value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }
}
