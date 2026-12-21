package com.nilechainlabs.notification.exception;

/** Non-retryable contract error; messages exclude the original payload and invalid values. */
public class InvalidLearningEventException extends RuntimeException {
  public InvalidLearningEventException(String reason) {
    super(reason);
  }
}
