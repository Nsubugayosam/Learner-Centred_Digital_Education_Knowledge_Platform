package com.nilechainlabs.organisation.school;

import com.nilechainlabs.organisation.kafka.OrganisationEventWriter;
import com.nilechainlabs.organisation.school.SchoolModels.AssignRequest;
import com.nilechainlabs.organisation.school.SchoolModels.Assignment;
import com.nilechainlabs.organisation.school.SchoolModels.CreateClassRequest;
import com.nilechainlabs.organisation.school.SchoolModels.EnrolRequest;
import com.nilechainlabs.organisation.school.SchoolModels.Enrolment;
import com.nilechainlabs.organisation.school.SchoolModels.SchoolClass;
import com.nilechainlabs.organisation.web.OrganisationRequestException;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * School structure (SR-ORG-004; docs/platform/07 sections 25-30): classes, learner enrolment and
 * educator assignment, for SCHOOL organisations only. Academic years, streams and subject
 * offerings live in {@link SchoolStructureService}; a class may belong to a year, an enrolment may
 * name a stream of its class, and an educator may only be assigned a subject the school offers.
 *
 * <p>Only an ACTIVE ORG_ADMIN manages them. Enrolment needs the learner's ACTIVE LEARNER
 * membership and assignment the educator's ACTIVE EDUCATOR membership, so nobody is placed in a
 * class without having accepted membership first. Every read is limited to what the caller's own
 * relationship justifies: admins see all, educators see the classes they teach, learners see
 * their own. Non-members get the same 404 as an unknown organisation.
 */
@Service
public class SchoolService {
  private static final RowMapper<SchoolClass> CLASS = (rs, row) -> new SchoolClass(
      rs.getObject("class_id", UUID.class), rs.getObject("organisation_id", UUID.class),
      rs.getString("name"), rs.getString("education_level_reference"),
      rs.getObject("academic_year_id", UUID.class), rs.getString("status"),
      rs.getTimestamp("created_at").toInstant());
  private static final RowMapper<Enrolment> ENROLMENT = (rs, row) -> new Enrolment(
      rs.getObject("enrolment_id", UUID.class), rs.getObject("organisation_id", UUID.class),
      rs.getObject("class_id", UUID.class), rs.getObject("learner_id", UUID.class),
      rs.getObject("academic_year_id", UUID.class), rs.getObject("stream_id", UUID.class),
      rs.getString("status"), rs.getTimestamp("created_at").toInstant());

  private static RowMapper<Assignment> assignment(UUID viewer) {
    return (rs, row) -> new Assignment(
        rs.getObject("assignment_id", UUID.class), rs.getObject("organisation_id", UUID.class),
        rs.getObject("class_id", UUID.class), rs.getObject("educator_user_id", UUID.class),
        rs.getObject("subject_id", UUID.class), rs.getString("status"),
        rs.getTimestamp("created_at").toInstant(),
        viewer.equals(rs.getObject("educator_user_id", UUID.class)));
  }

  private final JdbcTemplate jdbc;
  private final OrganisationEventWriter events;
  private final Clock clock;

  /** Wires the owning-schema database, outbox writer and time source. */
  public SchoolService(JdbcTemplate jdbc, OrganisationEventWriter events, Clock clock) {
    this.jdbc = jdbc;
    this.events = events;
    this.clock = clock;
  }

  /** An admin creates a class in their school. */
  @Transactional
  public SchoolClass createClass(UUID userId, UUID organisationId, CreateClassRequest request) {
    requireSchoolAdmin(userId, organisationId);
    if (request == null || request.name() == null || request.name().isBlank()
        || request.name().trim().length() > 120) {
      throw bad("INVALID_NAME", "name is required (1-120 characters)");
    }
    if (request.educationLevelReference() != null
        && request.educationLevelReference().length() > 64) {
      throw bad("INVALID_LEVEL", "educationLevelReference is too long");
    }
    if (request.academicYearId() != null) {
      requireActiveYear(organisationId, request.academicYearId());
    }
    UUID classId = UUID.randomUUID();
    try {
      jdbc.update("INSERT INTO classes (class_id, organisation_id, name, education_level_reference,"
          + " academic_year_id) VALUES (?, ?, ?, ?, ?)", classId, organisationId,
          request.name().trim(), request.educationLevelReference(), request.academicYearId());
    } catch (DuplicateKeyException duplicate) {
      throw new OrganisationRequestException(409, "CLASS_EXISTS",
          "A class with that name already exists in that academic year");
    }
    return jdbc.queryForObject("SELECT * FROM classes WHERE class_id = ?", CLASS, classId);
  }

  /** Admins see every class; educators the classes they teach; learners their own classes. */
  public List<SchoolClass> listClasses(UUID userId, UUID organisationId) {
    requireMember(userId, organisationId);
    if (isAdmin(userId, organisationId)) {
      return jdbc.query("SELECT * FROM classes WHERE organisation_id = ? ORDER BY name", CLASS,
          organisationId);
    }
    return jdbc.query("""
        SELECT * FROM classes c WHERE c.organisation_id = ? AND (
          EXISTS (SELECT 1 FROM educator_assignments a WHERE a.class_id = c.class_id
                  AND a.educator_user_id = ? AND a.status = 'ACTIVE')
          OR EXISTS (SELECT 1 FROM enrolments e JOIN memberships m
                       ON m.organisation_id = e.organisation_id AND m.learner_id = e.learner_id
                     WHERE e.class_id = c.class_id AND e.status = 'ACTIVE' AND m.user_id = ?
                       AND m.status = 'ACTIVE'))
        ORDER BY c.name
        """, CLASS, organisationId, userId, userId);
  }

  /** An admin enrols a learner who has an ACTIVE LEARNER membership in this school. */
  @Transactional
  public Enrolment enrol(UUID userId, UUID organisationId, EnrolRequest request) {
    requireSchoolAdmin(userId, organisationId);
    if (request == null || request.classId() == null || request.learnerId() == null) {
      throw bad("INVALID_REQUEST", "classId and learnerId are required");
    }
    requireActiveClass(organisationId, request.classId());
    if (!hasActiveMembership(organisationId, "learner_id", request.learnerId(), "LEARNER")) {
      throw new OrganisationRequestException(409, "NOT_A_MEMBER",
          "The learner must accept a learner membership first");
    }
    if (request.streamId() != null) {
      Integer stream = jdbc.queryForObject("SELECT count(*) FROM streams WHERE stream_id = ? "
          + "AND class_id = ? AND status = 'ACTIVE'", Integer.class, request.streamId(),
          request.classId());
      if (stream == null || stream == 0) {
        throw new OrganisationRequestException(404, "STREAM_NOT_FOUND", "Stream not found");
      }
    }
    UUID yearId = classYear(request.classId());
    UUID enrolmentId = UUID.randomUUID();
    try {
      jdbc.update("INSERT INTO enrolments (enrolment_id, organisation_id, class_id, learner_id, "
          + "academic_year_id, stream_id) VALUES (?, ?, ?, ?, ?, ?)", enrolmentId, organisationId,
          request.classId(), request.learnerId(), yearId, request.streamId());
    } catch (DuplicateKeyException duplicate) {
      throw new OrganisationRequestException(409, "ALREADY_ENROLLED",
          "The learner is already enrolled in this class");
    }
    // Documented LearnerEnrolled fields (docs/platform/09 section 66); academicYearId and streamId
    // are null when the class has no year or no stream was chosen.
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("enrolmentId", enrolmentId);
    payload.put("learnerId", request.learnerId());
    payload.put("organisationId", organisationId);
    payload.put("academicYearId", yearId);
    payload.put("classId", request.classId());
    payload.put("streamId", request.streamId());
    events.fact("LearnerEnrolled", "Enrolment", enrolmentId, organisationId.toString(),
        clock.instant(), payload);
    return jdbc.queryForObject("SELECT * FROM enrolments WHERE enrolment_id = ?", ENROLMENT,
        enrolmentId);
  }

  /** Admins see all; educators the learners in classes they teach; learners their own. */
  public List<Enrolment> listEnrolments(UUID userId, UUID organisationId, UUID classId) {
    requireMember(userId, organisationId);
    if (isAdmin(userId, organisationId)) {
      return jdbc.query("SELECT * FROM enrolments WHERE organisation_id = ? "
          + "AND (CAST(? AS uuid) IS NULL OR class_id = ?) ORDER BY created_at", ENROLMENT,
          organisationId, classId, classId);
    }
    return jdbc.query("""
        SELECT e.* FROM enrolments e WHERE e.organisation_id = ? AND e.status = 'ACTIVE'
          AND (CAST(? AS uuid) IS NULL OR e.class_id = ?) AND (
            EXISTS (SELECT 1 FROM educator_assignments a WHERE a.class_id = e.class_id
                    AND a.educator_user_id = ? AND a.status = 'ACTIVE')
            OR EXISTS (SELECT 1 FROM memberships m WHERE m.organisation_id = e.organisation_id
                       AND m.learner_id = e.learner_id AND m.user_id = ? AND m.status = 'ACTIVE'))
        ORDER BY e.created_at
        """, ENROLMENT, organisationId, classId, classId, userId, userId);
  }

  /** An admin assigns an ACTIVE EDUCATOR member to teach a subject to a class. */
  @Transactional
  public Assignment assign(UUID userId, UUID organisationId, AssignRequest request) {
    requireSchoolAdmin(userId, organisationId);
    if (request == null || request.classId() == null || request.educatorUserId() == null
        || request.subjectId() == null) {
      throw bad("INVALID_REQUEST", "classId, educatorUserId and subjectId are required");
    }
    requireActiveClass(organisationId, request.classId());
    if (!hasActiveMembership(organisationId, "user_id", request.educatorUserId(), "EDUCATOR")) {
      throw new OrganisationRequestException(409, "NOT_A_MEMBER",
          "The educator must accept an educator membership first");
    }
    UUID yearId = classYear(request.classId());
    Integer offered = jdbc.queryForObject("SELECT count(*) FROM subject_offerings WHERE "
        + "organisation_id = ? AND subject_id = ? AND status = 'ACTIVE' AND "
        + "(academic_year_id IS NULL OR academic_year_id = ?)", Integer.class, organisationId,
        request.subjectId(), yearId);
    if (offered == null || offered == 0) {
      throw new OrganisationRequestException(409, "SUBJECT_NOT_OFFERED",
          "The school must offer that subject for this class's year first");
    }
    UUID assignmentId = UUID.randomUUID();
    try {
      jdbc.update("INSERT INTO educator_assignments (assignment_id, organisation_id, class_id, "
          + "educator_user_id, subject_id, academic_year_id) VALUES (?, ?, ?, ?, ?, ?)",
          assignmentId, organisationId, request.classId(), request.educatorUserId(),
          request.subjectId(), yearId);
    } catch (DuplicateKeyException duplicate) {
      throw new OrganisationRequestException(409, "ALREADY_ASSIGNED",
          "That educator already teaches that subject to this class");
    }
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("assignmentId", assignmentId);
    payload.put("organisationId", organisationId);
    payload.put("educatorUserId", request.educatorUserId());
    payload.put("subjectId", request.subjectId());
    payload.put("classId", request.classId());
    events.fact("EducatorAssigned", "EducatorAssignment", assignmentId,
        organisationId.toString(), clock.instant(), payload);
    return jdbc.queryForObject("SELECT * FROM educator_assignments WHERE assignment_id = ?",
        assignment(userId), assignmentId);
  }

  /** Admins see all; educators their own; learners the teachers of their own classes. */
  public List<Assignment> listAssignments(UUID userId, UUID organisationId) {
    requireMember(userId, organisationId);
    if (isAdmin(userId, organisationId)) {
      return jdbc.query("SELECT * FROM educator_assignments WHERE organisation_id = ? "
          + "ORDER BY created_at", assignment(userId), organisationId);
    }
    return jdbc.query("""
        SELECT a.* FROM educator_assignments a WHERE a.organisation_id = ? AND a.status = 'ACTIVE'
          AND (a.educator_user_id = ? OR EXISTS (
            SELECT 1 FROM enrolments e JOIN memberships m
              ON m.organisation_id = e.organisation_id AND m.learner_id = e.learner_id
            WHERE e.class_id = a.class_id AND e.status = 'ACTIVE' AND m.user_id = ?
              AND m.status = 'ACTIVE'))
        ORDER BY a.created_at
        """, assignment(userId), organisationId, userId, userId);
  }

  void requireMember(UUID userId, UUID organisationId) {
    Integer live = jdbc.queryForObject("SELECT count(*) FROM memberships WHERE organisation_id = ? "
        + "AND user_id = ? AND status = 'ACTIVE'", Integer.class, organisationId, userId);
    if (live == null || live == 0) {
      throw new OrganisationRequestException(404, "NOT_FOUND", "Organisation not found");
    }
  }

  void requireSchoolAdmin(UUID userId, UUID organisationId) {
    requireMember(userId, organisationId);
    if (!isAdmin(userId, organisationId)) {
      throw new OrganisationRequestException(403, "ADMIN_ONLY",
          "Only an organisation admin can do this");
    }
    String type = jdbc.queryForObject("SELECT organisation_type FROM organisations "
        + "WHERE organisation_id = ?", String.class, organisationId);
    if (!"SCHOOL".equals(type)) {
      throw new OrganisationRequestException(409, "NOT_A_SCHOOL",
          "Classes are available for school organisations only");
    }
  }

  boolean isAdmin(UUID userId, UUID organisationId) {
    Integer count = jdbc.queryForObject("SELECT count(*) FROM memberships WHERE "
        + "organisation_id = ? AND user_id = ? AND membership_role = 'ORG_ADMIN' "
        + "AND status = 'ACTIVE'", Integer.class, organisationId, userId);
    return count != null && count > 0;
  }

  private boolean hasActiveMembership(UUID organisationId, String column, UUID id, String role) {
    Integer count = jdbc.queryForObject("SELECT count(*) FROM memberships WHERE "
        + "organisation_id = ? AND " + column + " = ? AND membership_role = ? "
        + "AND status = 'ACTIVE'", Integer.class, organisationId, id, role);
    return count != null && count > 0;
  }

  void requireActiveClass(UUID organisationId, UUID classId) {
    Integer count = jdbc.queryForObject("SELECT count(*) FROM classes WHERE class_id = ? "
        + "AND organisation_id = ? AND status = 'ACTIVE'", Integer.class, classId, organisationId);
    if (count == null || count == 0) {
      throw new OrganisationRequestException(404, "CLASS_NOT_FOUND", "Class not found");
    }
  }

  void requireActiveYear(UUID organisationId, UUID academicYearId) {
    Integer count = jdbc.queryForObject("SELECT count(*) FROM academic_years WHERE "
        + "academic_year_id = ? AND organisation_id = ? AND status = 'ACTIVE'", Integer.class,
        academicYearId, organisationId);
    if (count == null || count == 0) {
      throw new OrganisationRequestException(404, "ACADEMIC_YEAR_NOT_FOUND",
          "Academic year not found");
    }
  }

  private UUID classYear(UUID classId) {
    return jdbc.queryForObject("SELECT academic_year_id FROM classes WHERE class_id = ?",
        UUID.class, classId);
  }

  static OrganisationRequestException bad(String code, String message) {
    return new OrganisationRequestException(400, code, message);
  }
}
