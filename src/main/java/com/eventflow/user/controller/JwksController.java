package com.eventflow.user.controller;

import com.nimbusds.jose.jwk.RSAKey;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@RestController
@Tag(
  name = "Public Keys",
  description = "JWT verification key distribution"
)
public class JwksController {

  private final RSAKey publicJwk;

  public JwksController(RSAKey publicJwk) {
    this.publicJwk = publicJwk;
  }

  @Operation(
    summary = "Retrieve JSON Web Key Set",
    description = """
      Returns public RSA verification keys used
      by Envoy Gateway and protected microservices.
      
      Private signing key parameters are never exposed.
      """
  )
  @ApiResponse(
    responseCode = "200",
    description = "Public JWKS successfully retrieved",
    content = @Content(
      mediaType = "application/json",
      examples = @ExampleObject(
        value = """
          {
            "keys": [
              {
                "kty": "RSA",
                "kid": "example-key-id",
                "use": "sig",
                "alg": "RS256",
                "n": "example-public-modulus",
                "e": "AQAB"
              }
            ]
          }
          """
      )
    )
  )
  @GetMapping(
    value = "/.well-known/jwks.json",
    produces = MediaType.APPLICATION_JSON_VALUE
  )
  public ResponseEntity<Map<String, Object>> getJwks() {
    Map<String, Object> jwks = Map.of(
      "keys",
      List.of(publicJwk.toPublicJWK().toJSONObject())
    );

    return ResponseEntity.ok()
      .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
      .body(jwks);
  }
}