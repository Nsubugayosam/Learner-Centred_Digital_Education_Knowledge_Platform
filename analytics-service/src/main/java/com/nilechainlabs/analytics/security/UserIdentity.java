package com.nilechainlabs.analytics.security;

import com.nilechainlabs.analytics.web.AnalyticsRequestException;
import java.util.UUID;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Resolves the same canonical Authentication identity for all Analytics routes. */
public final class UserIdentity {
  private UserIdentity() {}

  /** Missing or malformed identity fails closed, even when a token otherwise validates. */
  public static UUID userId(JwtAuthenticationToken auth) {
    try {
      String claim = auth.getToken().getClaimAsString("userId");
      UUID id = UUID.fromString(claim);
      if (!id.toString().equalsIgnoreCase(claim)) {
        throw new IllegalArgumentException();
      }
      return id;
    } catch (RuntimeException invalidClaim) {
      throw new AnalyticsRequestException(
          401, "INVALID_IDENTITY", "Valid user identity required");
    }
  }
}
