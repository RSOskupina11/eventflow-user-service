package com.eventflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(

  @Schema(example = "demo@example.com")
  @NotBlank(message = "Email is required")
  @Email(message = "Email must be valid")
  @Size(max = 254, message = "Email is too long")
  String email,

  @Schema(
    example = "ExamplePassword123",
    format = "password",
    accessMode = Schema.AccessMode.WRITE_ONLY
  )
  @NotBlank(message = "Password is required")
  @Size(max = 72, message = "Password is too long")
  String password

) {
}