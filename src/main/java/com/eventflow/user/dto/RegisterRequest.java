package com.eventflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(

  @Schema(example = "demo@example.com")
  @NotBlank(message = "Email is required")
  @Email(message = "Email must be valid")
  @Size(max = 254, message = "Email is too long")
  String email,

  @Schema(
    example = "ExamplePassword123",
    description = """
      Between 12 and 72 characters,
      with a maximum of 72 UTF-8 bytes.
      """,
    format = "password",
    accessMode = Schema.AccessMode.WRITE_ONLY
  )
  @NotBlank(message = "Password is required")
  @Size(
    min = 12,
    max = 72,
    message = "Password must be between 12 and 72 characters"
  )
  String password,

  @Schema(example = "Jane")
  @NotBlank(message = "First name is required")
  @Size(max = 100, message = "First name is too long")
  String firstName,

  @Schema(example = "Doe")
  @NotBlank(message = "Last name is required")
  @Size(max = 100, message = "Last name is too long")
  String lastName

) {
}