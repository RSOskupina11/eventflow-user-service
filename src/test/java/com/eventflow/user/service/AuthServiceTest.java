package com.eventflow.user.service;

import com.eventflow.user.config.UserSettings;
import com.eventflow.user.dto.RegisterRequest;
import com.eventflow.user.dto.UserResponse;
import com.eventflow.user.entity.User;
import com.eventflow.user.exception.EmailAlreadyExistsException;
import com.eventflow.user.exception.InvalidPasswordException;
import com.eventflow.user.exception.RegistrationDisabledException;
import com.eventflow.user.repository.UserRepository;
import com.eventflow.user.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  @Mock
  private UserRepository userRepository;

  @Mock
  private PasswordEncoder passwordEncoder;

  @Mock
  private JwtService jwtService;

  @Spy
  private UserSettings userSettings = new UserSettings(com.eventflow.user.config.TestSettings.provider());

  @InjectMocks
  private AuthService authService;

  @Test
  void shouldRegisterUserSuccessfully() {

    RegisterRequest request = new RegisterRequest(
      "bojan@example.com",
      "MyExamplePassword123",
      "Bojan",
      "Dogandzic"
    );

    when(userRepository.existsByEmail("bojan@example.com"))
      .thenReturn(false);

    when(passwordEncoder.encode(request.password()))
      .thenReturn("hashed-password");

    when(userRepository.saveAndFlush(any(User.class)))
      .thenAnswer(invocation -> invocation.getArgument(0));

    UserResponse response = authService.register(request);

    assertEquals("bojan@example.com", response.email());
    assertEquals("Bojan", response.firstName());
    assertEquals("Dogandzic", response.lastName());

    ArgumentCaptor<User> captor =
      ArgumentCaptor.forClass(User.class);

    verify(userRepository).saveAndFlush(captor.capture());

    User savedUser = captor.getValue();

    assertEquals("hashed-password", savedUser.getPasswordHash());
    assertNotEquals(request.password(), savedUser.getPasswordHash());
  }

  @Test
  void shouldRejectDuplicateEmail() {

    RegisterRequest request = new RegisterRequest(
      "bojan@example.com",
      "MyExamplePassword123",
      "Bojan",
      "Dogandzic"
    );

    when(userRepository.existsByEmail("bojan@example.com"))
      .thenReturn(true);

    assertThrows(
      EmailAlreadyExistsException.class,
      () -> authService.register(request)
    );

    verify(userRepository, never())
      .saveAndFlush(any(User.class));

    verifyNoInteractions(passwordEncoder);
  }

  @Test
  void shouldNormalizeEmail() {

    RegisterRequest request = new RegisterRequest(
      "BOJAN@EXAMPLE.COM",
      "MyExamplePassword123",
      "Bojan",
      "Dogandzic"
    );

    when(userRepository.existsByEmail("bojan@example.com"))
      .thenReturn(false);

    when(passwordEncoder.encode(request.password()))
      .thenReturn("hashed-password");

    when(userRepository.saveAndFlush(any(User.class)))
      .thenAnswer(invocation -> invocation.getArgument(0));

    UserResponse response = authService.register(request);

    assertEquals("bojan@example.com", response.email());

    verify(userRepository)
      .existsByEmail("bojan@example.com");
  }

  @Test
  void shouldRejectPasswordExceeding72Bytes() {

    RegisterRequest request = new RegisterRequest(
      "bojan@example.com",
      "é".repeat(37),
      "Bojan",
      "Dogandzic"
    );

    when(userRepository.existsByEmail("bojan@example.com"))
      .thenReturn(false);

    assertThrows(
      InvalidPasswordException.class,
      () -> authService.register(request)
    );

    verifyNoInteractions(passwordEncoder);

    verify(userRepository, never())
      .saveAndFlush(any(User.class));
  }

  @Test
  void shouldRejectRegistrationWhenDisabled() {

    doReturn(false)
      .when(userSettings)
      .isRegistrationEnabled();

    RegisterRequest request = new RegisterRequest(
      "test@example.com",
      "ExamplePassword123!",
      "Test",
      "User"
    );

    assertThrows(
      RegistrationDisabledException.class,
      () -> authService.register(request)
    );

    verifyNoInteractions(
      userRepository,
      passwordEncoder,
      jwtService
    );
  }
}