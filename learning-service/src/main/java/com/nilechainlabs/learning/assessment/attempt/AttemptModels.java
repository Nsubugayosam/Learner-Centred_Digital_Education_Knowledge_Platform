package com.nilechainlabs.learning.assessment.attempt;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Learner-safe views only: never the author's expected answer, explanation or other key data. */
public final class AttemptModels {
  private AttemptModels() {}

  /** Discovery entry for the OPEN attempt-access policy; no author identity, no answer keys. */
  public record OpenAssessment(UUID id, String title, String assessmentType, int itemCount) {}

  /** The learner's own answer; ownership and status transitions are server-controlled. */
  public record AnswerRequest(@NotNull UUID questionId, @NotBlank String answer) {}

  /** Summary without items; correctness per item is only ever visible once status is GRADED. */
  public record Attempt(UUID id, UUID assessmentId, String status, Instant startedAt,
      Instant submittedAt, Instant gradedAt, Integer score, int maximumScore) {}

  /** The learner's own prompt/answer/correctness; never expectedAnswer or explanation. */
  public record Item(UUID questionId, int position, String prompt, String answer,
      Boolean correct) {}

  /** The attempt summary plus its items, in the single learner-safe shape the API returns. */
  public record Detail(Attempt attempt, List<Item> items) {}
}
