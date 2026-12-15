package com.eventflow.user.security;

import org.springframework.beans.factory.annotation.Value;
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

  private final JwtEncoder jwtEncoder;
  private final String issuer;
  private final String audience;
  private final long expirationSeconds;

  private static final String DEFAULT_SCOPE = String.join(
    " ",
    "profile:read",
    "profile:write",
    "events:read",
    "events:write",
    "guests:read",
    "guests:write"
  );

  public JwtService(
    JwtEncoder jwtEncoder,
    @Value("${app.jwt.issuer}") String issuer,
    @Value("${app.jwt.audience}") String audience,
    @Value("${app.jwt.expiration-seconds}")
    long expirationSeconds
  ) {
    if (expirationSeconds <= 0) {
      throw new IllegalArgumentException("JWT expiration must be positive");
    }

    this.jwtEncoder = jwtEncoder;
    this.issuer = issuer;
    this.audience = audience;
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