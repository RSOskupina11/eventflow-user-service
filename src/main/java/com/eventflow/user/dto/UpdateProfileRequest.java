package com.eventflow.user.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(

  @Size(max = 100, message = "First name is too long")
  @Pattern(
    regexp = "(?sU).*\\S.*",
    message = "First name must not be blank"
  )
  String firstName,

  @Size(max = 100, message = "Last name is too long")
  @Pattern(
    regexp = "(?sU).*\\S.*",
    message = "Last name must not be blank"
  )
  String lastName

) {
}