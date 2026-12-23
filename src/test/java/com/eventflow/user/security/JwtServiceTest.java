package com.eventflow.user.security;

import com.eventflow.user.config.JwtConfig;
import com.eventflow.user.config.UserSettings;
import com.eventflow.etcd.config.ConfigurationProvider;
import org.springframework.mock.env.MockEnvironment;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

  private static final String ISSUER =
    "https://auth.dev.eventflow.example";

  private static final String AUDIENCE =
    "eventflow-api";

  private static final long EXPIRATION_SECONDS = 900;

  private static JwtService jwtService;
  private static JwtEncoder encoder;
  private static JwtDecoder decoder;

  private static UserSettings settings(String issuer, String audience) {
    var environment = new MockEnvironment()
      .withProperty("app.registration.enabled", "true")
      .withProperty("app.jwt.issuer", issuer)
      .withProperty("app.jwt.audience", audience)
      .withProperty("app.jwt.expiration-seconds", Long.toString(EXPIRATION_SECONDS));
    return new UserSettings(new ConfigurationProvider(environment, UserSettings.dynamicSchema()));
  }

  @BeforeAll
  static void setUp() throws Exception {

    KeyPairGenerator generator =
      KeyPairGenerator.getInstance("RSA");

    generator.initialize(2048);

    KeyPair keyPair = generator.generateKeyPair();

    RSAPublicKey publicKey =
      (RSAPublicKey) keyPair.getPublic();

    RSAPrivateKey privateKey =
      (RSAPrivateKey) keyPair.getPrivate();

    JwtConfig config = new JwtConfig();

    encoder = config.jwtEncoder(publicKey, privateKey);

    decoder = config.jwtDecoder(publicKey, settings(ISSUER, AUDIENCE));

    jwtService = new JwtService(encoder, settings(ISSUER, AUDIENCE));
  }

  @Test
  void shouldGenerateValidToken() {

    UUID userId = UUID.randomUUID();

    String token = jwtService.generateToken(userId);

    Jwt jwt = decoder.decode(token);

    assertEquals(userId.toString(), jwt.getSubject());
    assertEquals(ISSUER, jwt.getIssuer().toString());
    assertEquals(List.of(AUDIENCE), jwt.getAudience());
    assertNotNull(jwt.getIssuedAt());
    assertNotNull(jwt.getExpiresAt());
    assertNotNull(jwt.getId());

    assertEquals(
      "RS256",
      jwt.getHeaders().get("alg")
    );

    assertNotNull(jwt.getHeaders().get("kid"));

    assertFalse(
      jwt.getHeaders().get("kid")
        .toString().isBlank()
    );

    assertEquals(
      "profile:read profile:write events:read events:write "
        + "guests:read guests:write",
      jwt.getClaimAsString("scope")
    );
  }

  @Test
  void shouldHaveCorrectExpirationTime() {

    String token =
      jwtService.generateToken(UUID.randomUUID());

    Jwt jwt = decoder.decode(token);

    assertEquals(
      jwt.getIssuedAt()
        .plusSeconds(EXPIRATION_SECONDS),
      jwt.getExpiresAt()
    );
  }

  @Test
  void shouldRejectWrongAudience() {

    JwtService wrongAudienceService = new JwtService(encoder, settings(ISSUER, "another-api"));

    String token = wrongAudienceService.generateToken(
      UUID.randomUUID()
    );

    assertThrows(
      JwtException.class,
      () -> decoder.decode(token)
    );
  }

  @Test
  void shouldRejectWrongIssuer() {

    JwtService wrongIssuerService = new JwtService(encoder, settings("https://other.example", AUDIENCE));

    String token = wrongIssuerService.generateToken(
      UUID.randomUUID()
    );

    assertThrows(
      JwtException.class,
      () -> decoder.decode(token)
    );
  }

  @Test
  void shouldRejectExpiredToken() {

    Instant now = Instant.now();

    JwtClaimsSet claims = JwtClaimsSet.builder()
      .issuer(ISSUER)
      .subject(UUID.randomUUID().toString())
      .audience(List.of(AUDIENCE))
      .issuedAt(now.minusSeconds(1800))
      .expiresAt(now.minusSeconds(300))
      .build();

    String token = encoder.encode(
      JwtEncoderParameters.from(
        JwsHeader.with(SignatureAlgorithm.RS256)
          .build(),
        claims
      )
    ).getTokenValue();

    assertThrows(
      JwtException.class,
      () -> decoder.decode(token)
    );
  }

  @Test
  void shouldRejectTokenSignedWithDifferentKey()
    throws Exception {

    KeyPairGenerator generator =
      KeyPairGenerator.getInstance("RSA");

    generator.initialize(2048);

    KeyPair differentKeyPair =
      generator.generateKeyPair();

    JwtEncoder differentEncoder = new JwtConfig()
      .jwtEncoder(
        (RSAPublicKey)
          differentKeyPair.getPublic(),
        (RSAPrivateKey)
          differentKeyPair.getPrivate()
      );

    JwtService differentService = new JwtService(differentEncoder, settings(ISSUER, AUDIENCE));

    String token = differentService.generateToken(
      UUID.randomUUID()
    );

    assertThrows(
      JwtException.class,
      () -> decoder.decode(token)
    );
  }
}