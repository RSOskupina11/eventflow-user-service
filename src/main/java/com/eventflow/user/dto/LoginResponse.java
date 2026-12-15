package com.eventflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record LoginResponse(

  @Schema(
    description = "RS256-signed JWT access token",
    example = "eyJhbGciOiJSUzI1NiJ9..."
  )
  String accessToken,

  @Schema(example = "Bearer")
  String tokenType,

  @Schema(
    description = "Access token lifetime in seconds",
    example = "900"
  )
  long expiresIn

) {
}