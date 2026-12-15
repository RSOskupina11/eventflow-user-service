package com.eventflow.user.exception;

public class InvalidProfileUpdateException
  extends RuntimeException {

  public InvalidProfileUpdateException() {
    super("At least one profile field must be provided");
  }
}