package com.nilechainlabs.learning.activity;

import jakarta.validation.constraints.NotNull;

/** Lifecycle commands exclude timestamps, owner identity and relationship context. */
public record ActivityStatusRequest(@NotNull Status status) {
  /** Server-controlled lifecycle; repeated current-state commands are idempotent. */
  public enum Status { PLANNED, ACTIVE, COMPLETED }
}
