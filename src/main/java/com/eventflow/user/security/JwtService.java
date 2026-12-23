package com.eventflow.user.security;

import com.eventflow.user.config.UserSettings;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {

  private static final String DEFAULT_SCOPE = String.join(
    " ",
    "profile:read",
    "profile:write",
    "events:read",
    "events:write",
    "guests:read",
    "guests:write"
  );
  private final JwtEncoder jwtEncoder;
  private final String issuer;
  private final String audience;
  private final long expirationSeconds;

  public JwtService(JwtEncoder jwtEncoder, UserSettings settings) {
    long expirationSeconds = settings.getJwtExpirationSeconds();
    if (expirationSeconds <= 0) {
      throw new IllegalArgumentException("JWT expiration must be positive");
    }

    this.jwtEncoder = jwtEncoder;
    this.issuer = settings.getJwtIssuer();
    this.audience = settings.getJwtAudience();
    this.expirationSeconds = expirationSeconds;
  }

  public String generateToken(UUID userId) {
    Instant now = Instant.now();

    JwtClaimsSet claims = JwtClaimsSet.builder()
      .issuer(issuer)
      .subject(userId.toString())
      .audience(List.of(audience))
      .issuedAt(now)
      .expiresAt(now.plusSeconds(expirationSeconds))
      .id(UUID.randomUUID().toString())
      .claim("scope", DEFAULT_SCOPE)
      .build();

    JwsHeader header = JwsHeader
      .with(SignatureAlgorithm.RS256)
      .build();

    return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
  }

  public long getExpirationSeconds() {
    return expirationSeconds;
  }
}