package com.nilechainlabs.progress.exception;

/** Thrown for a malformed or untrusted LearnerCreated event; triggers Kafka retry/DLT handling. */
public class InvalidLearnerEventException extends RuntimeException {
  public InvalidLearnerEventException(String message) {
    super(message);
  }
}
