package com.eventflow.user.controller;

import com.eventflow.user.entity.User;
import com.eventflow.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

  private static final String PASSWORD =
    "MyExamplePassword123";
  private final String testEmail =
    "test-" + UUID.randomUUID() + "@example.com";
  @Autowired
  private MockMvc mockMvc;
  @Autowired
  private UserRepository userRepository;
  @Autowired
  private PasswordEncoder passwordEncoder;

  @AfterEach
  void cleanUp() {
    userRepository.findByEmail(testEmail)
      .ifPresent(userRepository::delete);
  }

  private String registrationJson() {
    return """
      {
          "email": "%s",
          "password": "%s",
          "firstName": "Test",
          "lastName": "User"
      }
      """.formatted(testEmail, PASSWORD);
  }

  @Test
  void shouldRegisterUser() throws Exception {

    mockMvc.perform(post("/api/auth/register")
        .contentType(MediaType.APPLICATION_JSON)
        .content(registrationJson()))

      .andExpect(status().isCreated())
      .andExpect(jsonPath("$.id").isNotEmpty())
      .andExpect(jsonPath("$.email").value(testEmail))
      .andExpect(jsonPath("$.firstName").value("Test"))
      .andExpect(jsonPath("$.lastName").value("User"))
      .andExpect(jsonPath("$.password").doesNotExist())
      .andExpect(jsonPath("$.passwordHash").doesNotExist());

    User savedUser = userRepository.findByEmail(testEmail)
      .orElseThrow();

    assertNotEquals(PASSWORD, savedUser.getPasswordHash());

    assertTrue(passwordEncoder.matches(
      PASSWORD,
      savedUser.getPasswordHash()
    ));
  }

  @Test
  void shouldRejectDuplicateEmail() throws Exception {

    mockMvc.perform(post("/api/auth/register")
        .contentType(MediaType.APPLICATION_JSON)
        .content(registrationJson()))
      .andExpect(status().isCreated());

    mockMvc.perform(post("/api/auth/register")
        .contentType(MediaType.APPLICATION_JSON)
        .content(registrationJson()))

      .andExpect(status().isConflict())
      .andExpect(jsonPath("$.status").value(409))
      .andExpect(jsonPath("$.title")
        .value("Email already registered"));
  }

  @Test
  void shouldRejectInvalidRegistration() throws Exception {

    String invalidJson = """
      {
          "email": "%s",
          "password": "123",
          "firstName": "",
          "lastName": "User"
      }
      """.formatted(testEmail);

    mockMvc.perform(post("/api/auth/register")
        .contentType(MediaType.APPLICATION_JSON)
        .content(invalidJson))

      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.status").value(400))
      .andExpect(jsonPath("$.errors.password").exists())
      .andExpect(jsonPath("$.errors.firstName").exists());

    assertFalse(userRepository.existsByEmail(testEmail));
  }

  @Test
  void shouldRejectInvalidEmail() throws Exception {

    String invalidJson = """
      {
          "email": "invalid-email",
          "password": "MyExamplePassword123",
          "firstName": "Test",
          "lastName": "User"
      }
      """;

    mockMvc.perform(post("/api/auth/register")
        .contentType(MediaType.APPLICATION_JSON)
        .content(invalidJson))

      .andExpect(status().isBadRequest())
      .andExpect(jsonPath("$.errors.email").exists());
  }
}