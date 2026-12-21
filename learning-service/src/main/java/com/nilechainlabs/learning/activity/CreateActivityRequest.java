package com.nilechainlabs.learning.activity;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * A learner's own reading/guided activity, or (with learnerId) learning an educator assigns to a
 * learner within exactly one organisation or coaching context (SR-LNG-004/005). References never
 * grant content access, and the server alone decides whether the context authorises the caller.
 */
public record CreateActivityRequest(@NotNull Type activityType, UUID conceptId, UUID resourceId,
    UUID learnerId, UUID organisationId, UUID coachRelationshipId) {
  /** Independent activity: no learner, organisation or relationship context. */
  public CreateActivityRequest(Type activityType, UUID conceptId, UUID resourceId) {
    this(activityType, conceptId, resourceId, null, null, null);
  }

  /** PRACTICE may only be assigned; a learner's own practice uses the practice workflow. */
  public enum Type { READING, GUIDED_LEARNING, PRACTICE }

  boolean assignment() {
    return learnerId != null || organisationId != null || coachRelationshipId != null;
  }
}
