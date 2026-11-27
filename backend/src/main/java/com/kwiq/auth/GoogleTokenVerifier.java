package com.kwiq.auth;
import com.kwiq.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;
import java.util.Set;

/** Verifies a Google Identity Services ID token: signature (Google JWKS), expiry, issuer, audience, verified email. */
@Component
public class GoogleTokenVerifier {
  public record GoogleUser(String email, String name) {}
  private static final Set<String> ISSUERS = Set.of("https://accounts.google.com", "accounts.google.com");
  private final String clientId; private final JwtDecoder decoder;

  public GoogleTokenVerifier(@Value("${kwiq.google.client-id:}") String clientId) {
    this.clientId = clientId;
    this.decoder = NimbusJwtDecoder.withJwkSetUri("https://www.googleapis.com/oauth2/v3/certs").build();
  }

  public GoogleUser verify(String idToken) {
    if (clientId.isBlank()) throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Google sign-in is not configured");
    try {
      Jwt jwt = decoder.decode(idToken);
      boolean ok = ISSUERS.contains(jwt.getClaimAsString("iss"))
        && jwt.getAudience() != null && jwt.getAudience().contains(clientId)
        && Boolean.TRUE.equals(jwt.getClaim("email_verified"))
        && jwt.getClaimAsString("email") != null;
      if (!ok) throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Google token");
      return new GoogleUser(jwt.getClaimAsString("email"), jwt.getClaimAsString("name"));
    } catch (JwtException e) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Google token");
    }
  }
}
