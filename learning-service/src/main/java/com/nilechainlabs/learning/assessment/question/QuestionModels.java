package com.nilechainlabs.learning.assessment.question;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Draft authoring contracts; answer keys must never be reused as learner-facing DTOs. */
public final class QuestionModels {
  private QuestionModels() {}

  /** Initial supported type; other documented types require their own validated marking rules. */
  public enum Type { NUMERIC }

  /** Where the wording came from; the author always supplies and owns the key (CHG-051). */
  public enum Origin { AUTHORED, AI_ASSISTED }

  /**
   * Ownership/status/version are server-controlled, not accepted from the caller. An omitted
   * origin means AUTHORED; AI_ASSISTED marks a question the author built from an AI draft.
   */
  public record Create(@NotNull Type questionType, @NotNull UUID conceptId, UUID learningOutcomeId,
      @NotBlank @Size(max = 4000) String prompt,
      @NotBlank @Size(max = 64) String expectedAnswer,
      @NotBlank @Size(max = 4000) String explanation, Origin origin) {}

  /** Private creator-only representation, including the draft key and stable version identity. */
  public record Draft(UUID id, UUID questionVersionId, int version, Type questionType,
      UUID conceptId, UUID learningOutcomeId, String prompt, String expectedAnswer,
      String explanation, String status, Origin origin, UUID createdByUserId, Instant createdAt) {}
}
