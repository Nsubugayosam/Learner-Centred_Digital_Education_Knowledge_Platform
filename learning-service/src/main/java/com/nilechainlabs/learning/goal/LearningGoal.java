package com.nilechainlabs.learning.goal;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Personal intention, without assessment or mastery authority. */
public record LearningGoal(UUID id, UUID learnerId, String title, String description,
    LocalDate targetDate, UUID createdByUserId, Instant createdAt, Instant updatedAt) {}
