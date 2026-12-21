package com.nilechainlabs.analytics.exception;

/** Non-retryable contract error; messages exclude the original payload and invalid values. */
public class InvalidAnalyticsEventException extends RuntimeException {
  public InvalidAnalyticsEventException(String reason) {
    super(reason);
  }
}
