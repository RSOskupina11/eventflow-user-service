package com.eventflow.user.controller;

import com.eventflow.user.dto.RegisterRequest;
import com.eventflow.user.dto.UserResponse;
import com.eventflow.user.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.eventflow.user.dto.LoginRequest;
import com.eventflow.user.dto.LoginResponse;
import org.springframework.http.CacheControl;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

  private final AuthService authService;

  public AuthController(AuthService authService) {
    this.authService = authService;
  }

  @PostMapping("/register")
  public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
    UserResponse response = authService.register(request);

    return ResponseEntity
      .status(HttpStatus.CREATED)
      .body(response);
  }

  @PostMapping("/login")
  public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
    LoginResponse response = authService.login(request);

    return ResponseEntity.ok()
      .cacheControl(CacheControl.noStore())
      .header("Pragma", "no-cache")
      .body(response);
  }
}