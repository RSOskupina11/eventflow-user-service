package com.eventflow.user.exception;

public class RegistrationDisabledException
  extends RuntimeException {

  public RegistrationDisabledException() {
    super("User registration is temporarily disabled");
  }
}