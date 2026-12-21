package com.nilechainlabs.organisation.coaching;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Request and response shapes for coaching relationships (SR-ORG-005/006/007). */
public final class CoachingModels {
  private CoachingModels() {}

  /** The tutor is always the authenticated user; identity fields in the body are rejected. */
  public record CreateRequest(UUID learnerId, UUID subjectId, LocalDate endDate) {}

  /** The only learner-controlled transitions: ACTIVE (accept) or DECLINED. */
  public record UpdateRequest(String status) {}

  /** A relationship as seen by one of its two parties. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Relationship(UUID relationshipId, UUID learnerId, UUID tutorUserId, UUID subjectId,
      String status, LocalDate startDate, LocalDate endDate, String endedReason, Instant createdAt,
      Instant acceptedAt, Instant endedAt, String viewerRole) {
    /** The same relationship labelled from the caller's side: TUTOR or LEARNER. */
    public Relationship viewedBy(boolean learnerSide) {
      return new Relationship(relationshipId, learnerId, tutorUserId, subjectId, status, startDate,
          endDate, endedReason, createdAt, acceptedAt, endedAt, learnerSide ? "LEARNER" : "TUTOR");
    }
  }
}
