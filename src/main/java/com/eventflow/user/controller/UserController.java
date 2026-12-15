package com.eventflow.user.controller;

import com.eventflow.user.dto.UpdateProfileRequest;
import com.eventflow.user.dto.UserResponse;
import com.eventflow.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@Tag(
  name = "User Profile",
  description = "Manage the authenticated user's profile"
)
@SecurityRequirement(name = "bearerAuth")
public class UserController {

  private final UserService userService;

  public UserController(UserService userService) {
    this.userService = userService;
  }

  @Operation(
    summary = "Retrieve own profile",
    description = """
      Returns the authenticated user's profile.
      Requires the profile:read scope.
      """
  )
  @ApiResponses({
    @ApiResponse(
      responseCode = "200",
      description = "Profile retrieved successfully",
      content = @Content(
        mediaType = "application/json",
        schema = @Schema(
          implementation = UserResponse.class
        )
      )
    ),
    @ApiResponse(
      responseCode = "401",
      description = "Missing or invalid access token",
      content = @Content
    ),
    @ApiResponse(
      responseCode = "403",
      description = "Insufficient permissions",
      content = @Content
    ),
    @ApiResponse(
      responseCode = "404",
      description = "User not found",
      content = @Content(
        mediaType = "application/problem+json",
        schema = @Schema(
          implementation = ProblemDetail.class
        )
      )
    )
  })
  @GetMapping("/me")
  public UserResponse getCurrentUser(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
    UUID userId = UUID.fromString(jwt.getSubject());
    return userService.getCurrentUser(userId);
  }

  @Operation(
    summary = "Update own profile",
    description = """
      Updates the user's first name, last name or both.
      Omitted and null fields remain unchanged.
      At least one field must be provided.
      Requires the profile:write scope.
      """
  )
  @ApiResponses({
    @ApiResponse(
      responseCode = "200",
      description = "Profile successfully updated",
      content = @Content(
        mediaType = "application/json",
        schema = @Schema(
          implementation = UserResponse.class
        )
      )
    ),
    @ApiResponse(
      responseCode = "400",
      description = "Invalid profile update",
      content = @Content(
        mediaType = "application/problem+json",
        schema = @Schema(
          implementation = ProblemDetail.class
        )
      )
    ),
    @ApiResponse(
      responseCode = "401",
      description = "Missing or invalid access token",
      content = @Content
    ),
    @ApiResponse(
      responseCode = "403",
      description = "Insufficient permissions",
      content = @Content
    ),
    @ApiResponse(
      responseCode = "404",
      description = "User not found",
      content = @Content(
        mediaType = "application/problem+json",
        schema = @Schema(
          implementation = ProblemDetail.class
        )
      )
    )
  })
  @PatchMapping("/me")
  public UserResponse updateProfile(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt, @Valid @RequestBody UpdateProfileRequest request) {
    UUID userId = UUID.fromString(jwt.getSubject());
    return userService.updateProfile(userId, request);
  }
}