package com.nilechainlabs.progress.evidence;

import java.time.Instant;
import java.util.UUID;

/** Learner-safe evidence view: the fact and its outcome, never the source answers/questions. */
public final class EvidenceModels {
  private EvidenceModels() {}

  /** The fact and its outcome only; no source answers, questions or learner identity. */
  public record Evidence(UUID id, UUID conceptId, String evidenceType, Integer score,
      Integer maximumScore, Instant occurredAt) {}
}
