package com.eventflow.user.dto;

import com.eventflow.user.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(

  @Schema(example = "550e8400-e29b-41d4-a716-446655440000")
  UUID id,

  @Schema(example = "demo@example.com")
  String email,

  @Schema(example = "Jane")
  String firstName,

  @Schema(example = "Doe")
  String lastName,

  @Schema(example = "2026-12-15T10:00:00Z")
  Instant createdAt,

  @Schema(example = "2026-12-15T10:30:00Z")
  Instant updatedAt

) {

  public static UserResponse from(User user) {
    return new UserResponse(
      user.getId(),
      user.getEmail(),
      user.getFirstName(),
      user.getLastName(),
      user.getCreatedAt(),
      user.getUpdatedAt()
    );
  }
}