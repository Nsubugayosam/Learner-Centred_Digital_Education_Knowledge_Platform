package com.nilechainlabs.organisation.school;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Request and response shapes for school structure (SR-ORG-004). */
public final class SchoolModels {
  private SchoolModels() {}

  /** A class within a SCHOOL organisation, optionally within one of its academic years. */
  public record CreateClassRequest(String name, String educationLevelReference,
      UUID academicYearId) {}

  /** Enrols a learner who already has an ACTIVE LEARNER membership, optionally into a stream. */
  public record EnrolRequest(UUID classId, UUID learnerId, UUID streamId) {}

  /** Assigns an ACTIVE EDUCATOR member to teach one offered subject to one class. */
  public record AssignRequest(UUID classId, UUID educatorUserId, UUID subjectId) {}

  /** An academic year of the school (FR-018). */
  public record CreateAcademicYearRequest(String name, LocalDate startDate, LocalDate endDate) {}

  /** A stream within a class (FR-020). */
  public record CreateStreamRequest(UUID classId, String name) {}

  /** The school offers a curriculum subject, in every year or in one year (FR-021). */
  public record CreateOfferingRequest(UUID subjectId, UUID academicYearId) {}

  /** A class. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record SchoolClass(UUID classId, UUID organisationId, String name,
      String educationLevelReference, UUID academicYearId, String status, Instant createdAt) {}

  /** A learner's place in a class. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Enrolment(UUID enrolmentId, UUID organisationId, UUID classId, UUID learnerId,
      UUID academicYearId, UUID streamId, String status, Instant createdAt) {}

  /** An educator teaching a subject to a class; mine is true when the caller is that educator. */
  public record Assignment(UUID assignmentId, UUID organisationId, UUID classId,
      UUID educatorUserId, UUID subjectId, String status, Instant createdAt, boolean mine) {}

  /** An academic year. */
  public record AcademicYear(UUID academicYearId, UUID organisationId, String name,
      LocalDate startDate, LocalDate endDate, String status) {}

  /** A stream. */
  public record Stream(UUID streamId, UUID organisationId, UUID classId, String name,
      String status) {}

  /** A subject the school offers; academicYearId is absent when offered in every year. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record SubjectOffering(UUID subjectOfferingId, UUID organisationId, UUID subjectId,
      UUID academicYearId, String status) {}
}
