package com.eventflow.user.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Configuration
public class JwtConfig {

  @Bean
  public RSAPrivateKey rsaPrivateKey(@Value("${app.jwt.private-key-path}") String path) throws IOException {
    try (InputStream inputStream = Files.newInputStream(Path.of(path))) {
      return RsaKeyConverters.pkcs8().convert(inputStream);
    }
  }

  @Bean
  public RSAPublicKey rsaPublicKey(@Value("${app.jwt.public-key-path}") String path) throws IOException {
    try (InputStream inputStream = Files.newInputStream(Path.of(path))) {
      return RsaKeyConverters.x509().convert(inputStream);
    }
  }

  @Bean
  public JwtEncoder jwtEncoder(RSAPublicKey publicKey, RSAPrivateKey privateKey) {
    if (!publicKey.getModulus().equals(privateKey.getModulus())) {
      throw new IllegalStateException("RSA public and private keys do not match");
    }
    return NimbusJwtEncoder
      .withKeyPair(publicKey, privateKey)
      .algorithm(SignatureAlgorithm.RS256)
      .build();
  }

  @Bean
  public JwtDecoder jwtDecoder(RSAPublicKey publicKey, @Value("${app.jwt.issuer}") String issuer, @Value("${app.jwt.audience}") String audience) {

    NimbusJwtDecoder decoder = NimbusJwtDecoder
      .withPublicKey(publicKey)
      .signatureAlgorithm(SignatureAlgorithm.RS256)
      .build();

    JwtClaimValidator<List<String>> audienceValidator =
      new JwtClaimValidator<>(
        JwtClaimNames.AUD,
        audiences -> audiences != null
          && audiences.contains(audience)
      );

    JwtClaimValidator<Instant> expirationValidator =
      new JwtClaimValidator<>(
        JwtClaimNames.EXP,
        expiration -> expiration != null
      );

    JwtClaimValidator<String> subjectValidator =
      new JwtClaimValidator<>(
        JwtClaimNames.SUB,
        JwtConfig::isValidUuid
      );

    decoder.setJwtValidator(
      new DelegatingOAuth2TokenValidator<>(
        JwtValidators.createDefaultWithIssuer(issuer),
        audienceValidator,
        expirationValidator,
        subjectValidator
      )
    );

    return decoder;
  }

  private static boolean isValidUuid(String subject) {
    if (subject == null) {
      return false;
    }

    try {
      UUID uuid = UUID.fromString(subject);
      return uuid.toString().equalsIgnoreCase(subject);
    } catch (IllegalArgumentException exception) {
      return false;
    }
  }
}