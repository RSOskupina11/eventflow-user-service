package com.eventflow.user.service;

import com.eventflow.user.config.UserSettings;
import com.eventflow.user.dto.LoginRequest;
import com.eventflow.user.dto.LoginResponse;
import com.eventflow.user.dto.RegisterRequest;
import com.eventflow.user.dto.UserResponse;
import com.eventflow.user.entity.User;
import com.eventflow.user.exception.EmailAlreadyExistsException;
import com.eventflow.user.exception.InvalidCredentialsException;
import com.eventflow.user.exception.InvalidPasswordException;
import com.eventflow.user.exception.RegistrationDisabledException;
import com.eventflow.user.repository.UserRepository;
import com.eventflow.user.security.JwtService;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {

  private static final String DUMMY_PASSWORD_HASH = "$2a$10$N9qo8uLOickgx2ZMRZoMyectJAKJcqJCqMEMRhGoa47.7A0pEm8KK";

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;
  private final UserSettings userSettings;

  public AuthService(
    UserRepository userRepository,
    PasswordEncoder passwordEncoder,
    JwtService jwtService,
    UserSettings userSettings
  ) {
    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
    this.jwtService = jwtService;
    this.userSettings = userSettings;
  }

  @Transactional
  public UserResponse register(RegisterRequest request) {
    if (!userSettings.isRegistrationEnabled()) {
      throw new RegistrationDisabledException();
    }

    String email = request.email().strip().toLowerCase(Locale.ROOT);

    if (userRepository.existsByEmail(email)) {
      throw new EmailAlreadyExistsException();
    }

    if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
      throw new InvalidPasswordException("Password must not exceed 72 UTF-8 bytes");
    }

    String passwordHash = passwordEncoder.encode(request.password());

    User user = new User(email, passwordHash, request.firstName().strip(), request.lastName().strip());

    try {
      User savedUser = userRepository.saveAndFlush(user);
      return UserResponse.from(savedUser);
    } catch (DataIntegrityViolationException exception) {
      Throwable cause = exception.getMostSpecificCause();
      for (Throwable current = exception; current != null; current = current.getCause()) {
        if (current instanceof ConstraintViolationException violation && "users_email_key".equals(violation.getConstraintName())) {
          throw new EmailAlreadyExistsException();
        }
      }

      throw exception;
    }
  }

  @Transactional(readOnly = true)
  public LoginResponse login(LoginRequest request) {

    String email = request.email()
      .strip()
      .toLowerCase(Locale.ROOT);

    if (request.password()
      .getBytes(StandardCharsets.UTF_8).length > 72) {

      throw new InvalidCredentialsException();
    }

    User user = userRepository.findByEmail(email)
      .orElse(null);

    String passwordHash = user != null
      ? user.getPasswordHash()
      : DUMMY_PASSWORD_HASH;

    boolean passwordMatches = passwordEncoder.matches(
      request.password(),
      passwordHash
    );

    if (user == null || !passwordMatches) {
      throw new InvalidCredentialsException();
    }

    String accessToken =
      jwtService.generateToken(user.getId());

    return new LoginResponse(
      accessToken,
      "Bearer",
      jwtService.getExpirationSeconds()
    );
  }
}