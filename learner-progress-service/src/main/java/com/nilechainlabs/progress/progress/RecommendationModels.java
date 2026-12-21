package com.nilechainlabs.progress.progress;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * SR-PRG-007: Learner Progress owns recommendations. Each one is a logical pointer
 * (conceptId + suggested action types) the caller resolves into an actual journey — Learner
 * Progress does not call Learning/Knowledge synchronously to resolve a specific resource or
 * practice set (AGENTS.md §28-29); the frontend already composes conceptId-based links
 * independently elsewhere (e.g. Practice's own catalogue links to a concept's reading).
 */
public final class RecommendationModels {
  private RecommendationModels() {}

  /** Never a permanent label: recomputed from current Concept Progress on every read. */
  public record Recommendation(UUID conceptId, String reason, List<String> suggestedActions,
      Instant updatedAt) {}
}
