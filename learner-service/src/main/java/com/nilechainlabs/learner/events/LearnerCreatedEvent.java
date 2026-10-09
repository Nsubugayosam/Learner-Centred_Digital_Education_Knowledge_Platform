package com.nilechainlabs.learner.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/** Published to {@code education.learner.events} when a learner profile is first created
 *  (docs/platform/05-system-architecture.md §Learner Profile Created flow). */
@Getter @Builder @NoArgsConstructor @AllArgsConstructor
public class LearnerCreatedEvent {
    private UUID learnerId;
    private UUID userId;
    private Instant createdAt;
}
