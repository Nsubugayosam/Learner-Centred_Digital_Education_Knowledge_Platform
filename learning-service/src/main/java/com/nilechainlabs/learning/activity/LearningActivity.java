package com.nilechainlabs.learning.activity;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.UUID;

/**
 * Activity and session timing describe participation, not mastery or an official result. The
 * assignment context is present only when an educator assigned the activity (SR-LNG-004/005).
 */
public record LearningActivity(UUID id, UUID learnerId, String activityType, UUID conceptId,
    UUID resourceId, String status, Instant startedAt, Instant completedAt, Instant createdAt,
    Session session, @JsonInclude(JsonInclude.Include.NON_NULL) Assignment assignment) {
  /** A measured participation period, without conclusions about learning. */
  public record Session(UUID id, Instant startedAt, Instant endedAt, String status) {}

  /** Who assigned it and in which single context. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Assignment(UUID organisationId, UUID coachRelationshipId, UUID assignedByUserId) {}
}
