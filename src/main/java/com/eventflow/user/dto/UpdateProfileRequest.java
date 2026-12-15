package com.eventflow.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(

  @Schema(
    example = "Jane",
    description = "New first name; omit to keep unchanged"
  )
  @Size(max = 100, message = "First name is too long")
  @Pattern(
    regexp = "(?sU).*\\S.*",
    message = "First name must not be blank"
  )
  String firstName,

  @Schema(
    example = "Doe",
    description = "New last name; omit to keep unchanged"
  )
  @Size(max = 100, message = "Last name is too long")
  @Pattern(
    regexp = "(?sU).*\\S.*",
    message = "Last name must not be blank"
  )
  String lastName

) {
}