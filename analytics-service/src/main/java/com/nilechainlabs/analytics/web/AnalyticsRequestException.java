package com.nilechainlabs.analytics.web;

/** Contains only predefined safe codes/messages, never caller input. */
public class AnalyticsRequestException extends RuntimeException {
  private final int status;
  private final String code;

  /** Construct an error using server-defined values only. */
  public AnalyticsRequestException(int status, String code, String message) {
    super(message);
    this.status = status;
    this.code = code;
  }

  public int status() {
    return status;
  }

  public String code() {
    return code;
  }
}
