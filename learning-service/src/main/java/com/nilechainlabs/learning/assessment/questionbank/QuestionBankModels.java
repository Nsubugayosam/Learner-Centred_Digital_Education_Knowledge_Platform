package com.nilechainlabs.learning.assessment.questionbank;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Private author-owned grouping of existing draft questions; ownership/time are server-set. */
public final class QuestionBankModels {
  private QuestionBankModels() {}

  /** Caller-supplied fields only; ownership and identity are never accepted from the request. */
  public record Create(@NotBlank @Size(max = 200) String name,
      @Size(max = 2000) String description) {}

  /** Private author-owned representation, including the server-generated identity and timestamp. */
  public record Bank(UUID id, String name, String description, UUID createdByUserId,
      Instant createdAt) {}

  /** The question must already be owned by the same author; forged ownership is rejected. */
  public record AddQuestion(@NotNull UUID questionId) {}
}
