package com.eventflow.user.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RegisterRequestTest {

  private static ValidatorFactory factory;
  private static Validator validator;

  @BeforeAll
  static void setUp() {
    factory = Validation.buildDefaultValidatorFactory();
    validator = factory.getValidator();
  }

  @AfterAll
  static void tearDown() {
    factory.close();
  }

  @Test
  void validRegistrationShouldPass() {
    RegisterRequest request = new RegisterRequest(
      "mitar@example.com",
      "MyExamplePassword123",
      "Mitar",
      "Miric"
    );

    assertTrue(validator.validate(request).isEmpty());
  }

  @Test
  void invalidEmailShouldFail() {
    RegisterRequest request = new RegisterRequest(
      "invalid-email",
      "MyExamplePassword123",
      "Mitar",
      "Miric"
    );

    assertTrue(
      validator.validate(request).stream()
        .anyMatch(violation ->
          violation.getPropertyPath()
            .toString().equals("email"))
    );
  }

  @Test
  void shortPasswordShouldFail() {
    RegisterRequest request = new RegisterRequest(
      "mitar@example.com",
      "short",
      "Mitar",
      "Miric"
    );

    assertTrue(
      validator.validate(request).stream()
        .anyMatch(violation ->
          violation.getPropertyPath()
            .toString().equals("password"))
    );
  }

  @Test
  void blankFirstNameShouldFail() {
    RegisterRequest request = new RegisterRequest(
      "mitar@example.com",
      "MyExamplePassword123",
      "",
      "Miric"
    );

    assertTrue(
      validator.validate(request).stream()
        .anyMatch(violation ->
          violation.getPropertyPath()
            .toString().equals("firstName"))
    );
  }
}