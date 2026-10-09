package com.nilechainlabs.learning.activity;

import java.time.Instant;
import java.util.UUID;

/** Activity and session timing describe participation, not mastery or an official result. */
public record LearningActivity(UUID id, UUID learnerId, String activityType, UUID conceptId,
    UUID resourceId, String status, Instant startedAt, Instant completedAt, Instant createdAt,
    Session session) {
  /** A measured participation period, without conclusions about learning. */
  public record Session(UUID id, Instant startedAt, Instant endedAt, String status) {}
}
