package com.eventflow.user.service;

import com.eventflow.user.dto.UserResponse;
import com.eventflow.user.entity.User;
import com.eventflow.user.exception.UserNotFoundException;
import com.eventflow.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UserService {

  private final UserRepository userRepository;

  public UserService(UserRepository userRepository) {
    this.userRepository = userRepository;
  }

  @Transactional(readOnly = true)
  public UserResponse getCurrentUser(UUID userId) {

    User user = userRepository.findById(userId)
      .orElseThrow(UserNotFoundException::new);

    return UserResponse.from(user);
  }
}