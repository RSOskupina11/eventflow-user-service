package com.eventflow.user.service;

import com.eventflow.user.dto.RegisterRequest;
import com.eventflow.user.dto.UserResponse;
import com.eventflow.user.entity.User;
import com.eventflow.user.exception.EmailAlreadyExistsException;
import com.eventflow.user.exception.InvalidPasswordException;
import com.eventflow.user.repository.UserRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {

  private final UserRepository userRepository;
  private final PasswordEncoder passwordEncoder;

  public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {

    this.userRepository = userRepository;
    this.passwordEncoder = passwordEncoder;
  }

  @Transactional
  public UserResponse register(RegisterRequest request) {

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
}