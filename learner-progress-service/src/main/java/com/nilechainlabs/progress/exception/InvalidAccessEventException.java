package com.nilechainlabs.progress.exception;

/** Non-retryable contract error; messages exclude the original payload and invalid values. */
public class InvalidAccessEventException extends RuntimeException {
  public InvalidAccessEventException(String reason) {
    super(reason);
  }
}
