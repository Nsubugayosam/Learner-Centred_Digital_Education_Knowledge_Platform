package com.nilechainlabs.audit.exception;

/** Non-retryable contract error; messages exclude the original payload and invalid values. */
public class InvalidAuditEventException extends RuntimeException {
  public InvalidAuditEventException(String reason) {
    super(reason);
  }
}
