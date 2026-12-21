package com.nilechainlabs.progress.exception;

/** Non-retryable contract error; messages exclude the original payload and invalid values. */
public class InvalidEvidenceEventException extends RuntimeException {
  public InvalidEvidenceEventException(String reason) {
    super(reason);
  }
}
