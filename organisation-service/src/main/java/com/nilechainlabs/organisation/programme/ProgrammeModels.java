package com.nilechainlabs.organisation.programme;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Request and response shapes for programmes and cohorts (roadmap 79, FR-022). */
public final class ProgrammeModels {
  private ProgrammeModels() {}

  /** A programme; dates are optional, but an end must follow the start. */
  public record CreateProgrammeRequest(String name, String description, LocalDate startDate,
      LocalDate endDate) {}

  /** A cohort within one of the organisation's programmes. */
  public record CreateCohortRequest(UUID programmeId, String name) {}

  /** Places a learner who already has an ACTIVE LEARNER membership. */
  public record CohortEnrolRequest(UUID cohortId, UUID learnerId) {}

  /** Assigns an ACTIVE EDUCATOR member to teach one subject to one cohort. */
  public record CohortAssignRequest(UUID cohortId, UUID educatorUserId, UUID subjectId) {}

  /** A programme. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Programme(UUID programmeId, UUID organisationId, String name, String description,
      LocalDate startDate, LocalDate endDate, String status) {}

  /** A cohort. */
  public record Cohort(UUID cohortId, UUID organisationId, UUID programmeId, String name,
      String status) {}

  /** A learner's place in a cohort. */
  public record CohortEnrolment(UUID enrolmentId, UUID organisationId, UUID cohortId,
      UUID learnerId, String status, Instant createdAt) {}

  /** An educator teaching a subject to a cohort; mine is true when the caller is that educator. */
  public record CohortAssignment(UUID assignmentId, UUID organisationId, UUID cohortId,
      UUID educatorUserId, UUID subjectId, String status, Instant createdAt, boolean mine) {}
}
