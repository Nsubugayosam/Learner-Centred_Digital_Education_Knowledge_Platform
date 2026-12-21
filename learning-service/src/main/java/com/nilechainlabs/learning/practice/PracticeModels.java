package com.nilechainlabs.learning.practice;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Public practice views exclude answer keys, official grades and inferred mastery. */
public final class PracticeModels {
  private PracticeModels() {}

  /** A published immutable practice content version. */
  public record SetView(UUID id, String title, UUID conceptId, int version, int itemCount) {}

  /** Owner-scoped history summary without private response bodies. */
  public record Summary(UUID id, UUID learnerId, UUID practiceSetId, String title, UUID conceptId,
      int version, int attemptNumber, String status, Instant startedAt, Instant completedAt,
      Integer score, int maximumScore) {}

  /** Learner answer with persisted explanatory feedback, not an official marking record. */
  public record Answer(UUID id, UUID itemId, String answer, boolean correct, String feedback,
      Instant respondedAt) {}

  /** A question and its latest answer; earlier responses remain in bounded history. */
  public record Item(UUID id, int position, String prompt, String hint, Answer latestAnswer) {}

  /** Resume includes all questions and the latest 100 response-history records. */
  public record Attempt(Summary attempt, List<Item> items, List<Answer> responses) {}

  /** Only item identity and numeric answer are supplied by the learner. */
  public record ResponseRequest(@NotNull UUID itemId, @NotBlank @Size(max = 64) String answer) {}

  /** Empty commands reject caller-supplied score, ownership and status fields. */
  public record Command() {}
}
