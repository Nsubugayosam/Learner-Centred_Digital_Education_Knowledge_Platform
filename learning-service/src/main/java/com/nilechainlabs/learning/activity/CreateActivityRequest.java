package com.nilechainlabs.learning.activity;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Only personal reading/guided activity is accepted; references do not grant content access. */
public record CreateActivityRequest(@NotNull Type activityType, UUID conceptId, UUID resourceId) {
  /** Practice and revision have their own future workflow commands. */
  public enum Type { READING, GUIDED_LEARNING }
}
