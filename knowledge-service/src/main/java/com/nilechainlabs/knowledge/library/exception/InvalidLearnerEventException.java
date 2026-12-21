package com.nilechainlabs.knowledge.library.exception;

/** Non-retryable contract error; messages exclude the original payload and invalid values. */
public class InvalidLearnerEventException extends RuntimeException {
  public InvalidLearnerEventException(String reason) {
    super(reason);
  }
}
