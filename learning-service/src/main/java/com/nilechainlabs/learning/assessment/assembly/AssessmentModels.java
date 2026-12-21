package com.nilechainlabs.learning.assessment.assembly;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/** Private author-owned assembly of already-owned questions; status/time are server-controlled. */
public final class AssessmentModels {
  private AssessmentModels() {}

  /** Initial supported types; past papers and other types require their own documented rules. */
  public enum Type { QUIZ, TEST, ASSIGNMENT }

  /**
   * Who may attempt it (ADR 0003, amended by ADR 0007). OPEN: any learner. ORGANISATION_SCOPED:
   * only learners placed in a class or cohort the author teaches in that organisation. The other
   * reserved policies of ADR 0003 remain unsupported and are rejected as unknown values.
   */
  public enum AccessPolicy { OPEN, ORGANISATION_SCOPED }

  /**
   * Caller-supplied fields only; ownership, status and timestamps are never accepted here. An
   * omitted policy means OPEN; ORGANISATION_SCOPED requires the organisation it is scoped to.
   */
  public record Create(@NotBlank @Size(max = 200) String title, @NotNull Type assessmentType,
      AccessPolicy accessPolicy, UUID organisationId) {
    /** An OPEN assessment, as before ADR 0007. */
    public Create(String title, Type assessmentType) {
      this(title, assessmentType, null, null);
    }
  }

  /** The question must already be owned by the same author; forged ownership is rejected. */
  public record AddItem(@NotNull UUID questionId) {}

  /** Private author-owned representation, excluding items (fetched separately, ordered). */
  public record Assessment(UUID id, String title, Type assessmentType, String status,
      UUID createdByUserId, Instant createdAt, Instant publishedAt, AccessPolicy accessPolicy,
      UUID organisationId) {}

  /** One ordered, author-owned assembly entry; its question content is fetched separately. */
  public record Item(UUID questionId, int position) {}
}
