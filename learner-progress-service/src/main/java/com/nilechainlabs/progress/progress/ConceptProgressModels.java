package com.nilechainlabs.progress.progress;

import java.time.Instant;
import java.util.UUID;

/** Explainable by construction: every field the status was computed from is included. */
public final class ConceptProgressModels {
  private ConceptProgressModels() {}

  /** Roadmap §63 transparency: the caller can see exactly why the status is what it is. */
  public record Progress(UUID conceptId, String status, int modelVersion, int evidenceCount,
      int correctTotal, int possibleTotal, Instant updatedAt) {}

  /**
   * SR-PRG-009: one entry per actual status transition, never per recompute call. The totals are
   * a snapshot of the evidence that caused this transition — they are never updated while status
   * holds steady; {@link Progress} is the one that always reflects the current full aggregate.
   */
  public record HistoryEntry(String status, int modelVersion, int evidenceCount,
      int correctTotal, int possibleTotal, Instant changedAt) {}
}
