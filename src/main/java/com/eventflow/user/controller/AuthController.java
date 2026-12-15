package com.eventflow.user.controller;

import com.eventflow.user.dto.LoginRequest;
import com.eventflow.user.dto.LoginResponse;
import com.eventflow.user.dto.RegisterRequest;
import com.eventflow.user.dto.UserResponse;
import com.eventflow.user.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(
  name = "Authentication",
  description = "User registration and login"
)
public class AuthController {

  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  @Operation(
    summary = "Register a new user",
    description = """
      Creates a registered user account.
      The email address must be unique.
      The password is stored as a BCrypt hash.
      """
  )
  @ApiResponses({
    @ApiResponse(
      responseCode = "201",
      description = "User successfully registered",
      content = @Content(
        mediaType = "application/json",
        schema = @Schema(
          implementation = UserResponse.class
        )
      )
    ),
    @ApiResponse(
      responseCode = "400",
      description = "Invalid registration data",
      content = @Content(
        mediaType = "application/problem+json",
        schema = @Schema(
          implementation = ProblemDetail.class
        )
      )
    ),
    @ApiResponse(
      responseCode = "409",
      description = "Email already registered",
      content = @Content(
        mediaType = "application/problem+json",
        schema = @Schema(
          implementation = ProblemDetail.class
        )
      )
    ),
    @ApiResponse(
      responseCode = "503",
      description = "User registration is temporarily disabled",
      content = @Content(
        mediaType = "application/problem+json",
        schema = @Schema(
          implementation = ProblemDetail.class
        )
      )
    )
  })
  @PostMapping("/register")
  public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
    UserResponse response = authService.register(request);

    return ResponseEntity
      .status(HttpStatus.CREATED)
      .body(response);
  }

  @Operation(
    summary = "Authenticate a user",
    description = """
      Verifies the supplied email and password.
      Returns an RS256-signed JWT containing
      the user's UUID and authorization scopes.
      The default token lifetime is 900 seconds.
      """
  )
  @ApiResponses({
    @ApiResponse(
      responseCode = "200",
      description = "Authentication successful",
      content = @Content(
        mediaType = "application/json",
        schema = @Schema(
          implementation = LoginResponse.class
        )
      )
    ),
    @ApiResponse(
      responseCode = "400",
      description = "Invalid login request",
      content = @Content(
        mediaType = "application/problem+json",
        schema = @Schema(
          implementation = ProblemDetail.class
        )
      )
    ),
    @ApiResponse(
      responseCode = "401",
      description = "Invalid email or password",
      content = @Content(
        mediaType = "application/problem+json",
        schema = @Schema(
          implementation = ProblemDetail.class
        )
      )
    )
  })
  @PostMapping("/login")
  public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
    LoginResponse response = authService.login(request);

    return ResponseEntity.ok()
      .cacheControl(CacheControl.noStore())
      .header("Pragma", "no-cache")
      .body(response);
  }
}