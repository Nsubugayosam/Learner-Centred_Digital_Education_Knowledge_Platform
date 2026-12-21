package com.nilechainlabs.organisation.programme;

import com.nilechainlabs.organisation.kafka.OrganisationEventWriter;
import com.nilechainlabs.organisation.programme.ProgrammeModels.Cohort;
import com.nilechainlabs.organisation.programme.ProgrammeModels.CohortAssignRequest;
import com.nilechainlabs.organisation.programme.ProgrammeModels.CohortAssignment;
import com.nilechainlabs.organisation.programme.ProgrammeModels.CohortEnrolRequest;
import com.nilechainlabs.organisation.programme.ProgrammeModels.CohortEnrolment;
import com.nilechainlabs.organisation.programme.ProgrammeModels.CreateCohortRequest;
import com.nilechainlabs.organisation.programme.ProgrammeModels.CreateProgrammeRequest;
import com.nilechainlabs.organisation.programme.ProgrammeModels.Programme;
import com.nilechainlabs.organisation.web.OrganisationRequestException;
import java.time.Clock;
import java.time.LocalDate;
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
 * Programmes and cohorts (roadmap 79; docs/platform/06 section 26, 07 sections 31-32) for any
 * organisation type, so a coaching centre or holiday programme is not forced into school classes.
 *
 * <p>Only an ACTIVE ORG_ADMIN manages them. A cohort place needs the learner's ACTIVE LEARNER
 * membership and a cohort assignment the educator's ACTIVE EDUCATOR membership. Placement and
 * assignment publish the documented {@code LearnerEnrolled} / {@code EducatorAssigned} facts with
 * additive {@code programmeId} and {@code cohortId} (and {@code classId} null), keyed by
 * organisation, so downstream scope treats a cohort like a class. Reads follow the caller's own
 * relationship; non-members get the same 404 as an unknown organisation.
 */
@Service
public class ProgrammeService {
  private static final RowMapper<Programme> PROGRAMME = (rs, row) -> new Programme(
      rs.getObject("programme_id", UUID.class), rs.getObject("organisation_id", UUID.class),
      rs.getString("name"), rs.getString("description"),
      rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class),
      rs.getString("status"));
  private static final RowMapper<Cohort> COHORT = (rs, row) -> new Cohort(
      rs.getObject("cohort_id", UUID.class), rs.getObject("organisation_id", UUID.class),
      rs.getObject("programme_id", UUID.class), rs.getString("name"), rs.getString("status"));
  private static final RowMapper<CohortEnrolment> ENROLMENT = (rs, row) -> new CohortEnrolment(
      rs.getObject("enrolment_id", UUID.class), rs.getObject("organisation_id", UUID.class),
      rs.getObject("cohort_id", UUID.class), rs.getObject("learner_id", UUID.class),
      rs.getString("status"), rs.getTimestamp("created_at").toInstant());

  // A cohort the caller teaches (ACTIVE assignment) or is placed in (own ACTIVE enrolment).
  private static final String VISIBLE_COHORT = """
      (EXISTS (SELECT 1 FROM cohort_assignments a WHERE a.cohort_id = %1$s
               AND a.educator_user_id = ? AND a.status = 'ACTIVE')
       OR EXISTS (SELECT 1 FROM cohort_enrolments e JOIN memberships m
                    ON m.organisation_id = e.organisation_id AND m.learner_id = e.learner_id
                  WHERE e.cohort_id = %1$s AND e.status = 'ACTIVE' AND m.user_id = ?
                    AND m.status = 'ACTIVE'))
      """;

  private static RowMapper<CohortAssignment> assignment(UUID viewer) {
    return (rs, row) -> new CohortAssignment(rs.getObject("assignment_id", UUID.class),
        rs.getObject("organisation_id", UUID.class), rs.getObject("cohort_id", UUID.class),
        rs.getObject("educator_user_id", UUID.class), rs.getObject("subject_id", UUID.class),
        rs.getString("status"), rs.getTimestamp("created_at").toInstant(),
        viewer.equals(rs.getObject("educator_user_id", UUID.class)));
  }

  private final JdbcTemplate jdbc;
  private final OrganisationEventWriter events;
  private final Clock clock;

  /** Wires the owning-schema database, outbox writer and time source. */
  public ProgrammeService(JdbcTemplate jdbc, OrganisationEventWriter events, Clock clock) {
    this.jdbc = jdbc;
    this.events = events;
    this.clock = clock;
  }

  /** An admin creates a programme. */
  @Transactional
  public Programme createProgramme(UUID userId, UUID organisationId,
      CreateProgrammeRequest request) {
    requireAdmin(userId, organisationId);
    if (request == null || !validName(request.name())) {
      throw bad("INVALID_NAME", "name is required (1-120 characters)");
    }
    if (request.description() != null && request.description().length() > 1000) {
      throw bad("INVALID_DESCRIPTION", "description is too long");
    }
    if (request.startDate() != null && request.endDate() != null
        && !request.endDate().isAfter(request.startDate())) {
      throw bad("INVALID_DATES", "endDate must be after startDate");
    }
    UUID id = UUID.randomUUID();
    try {
      jdbc.update("INSERT INTO programmes (programme_id, organisation_id, name, description, "
          + "start_date, end_date) VALUES (?, ?, ?, ?, ?, ?)", id, organisationId,
          request.name().trim(), request.description(), request.startDate(), request.endDate());
    } catch (DuplicateKeyException duplicate) {
      throw new OrganisationRequestException(409, "PROGRAMME_EXISTS",
          "A programme with that name already exists");
    }
    return jdbc.queryForObject("SELECT * FROM programmes WHERE programme_id = ?", PROGRAMME, id);
  }

  /** Any member sees the organisation's programmes. */
  public List<Programme> listProgrammes(UUID userId, UUID organisationId) {
    requireMember(userId, organisationId);
    return jdbc.query("SELECT * FROM programmes WHERE organisation_id = ? ORDER BY name",
        PROGRAMME, organisationId);
  }

  /** An admin adds a cohort to an active programme. */
  @Transactional
  public Cohort createCohort(UUID userId, UUID organisationId, CreateCohortRequest request) {
    requireAdmin(userId, organisationId);
    if (request == null || request.programmeId() == null || !validName(request.name())) {
      throw bad("INVALID_REQUEST", "programmeId and name (1-120 characters) are required");
    }
    Integer live = jdbc.queryForObject("SELECT count(*) FROM programmes WHERE programme_id = ? "
        + "AND organisation_id = ? AND status = 'ACTIVE'", Integer.class, request.programmeId(),
        organisationId);
    if (live == null || live == 0) {
      throw new OrganisationRequestException(404, "PROGRAMME_NOT_FOUND", "Programme not found");
    }
    UUID id = UUID.randomUUID();
    try {
      jdbc.update("INSERT INTO cohorts (cohort_id, organisation_id, programme_id, name) "
          + "VALUES (?, ?, ?, ?)", id, organisationId, request.programmeId(),
          request.name().trim());
    } catch (DuplicateKeyException duplicate) {
      throw new OrganisationRequestException(409, "COHORT_EXISTS",
          "That programme already has a cohort with that name");
    }
    return jdbc.queryForObject("SELECT * FROM cohorts WHERE cohort_id = ?", COHORT, id);
  }

  /** Admins see every cohort; others only the cohorts they teach or are placed in. */
  public List<Cohort> listCohorts(UUID userId, UUID organisationId) {
    requireMember(userId, organisationId);
    if (isAdmin(userId, organisationId)) {
      return jdbc.query("SELECT * FROM cohorts WHERE organisation_id = ? ORDER BY name", COHORT,
          organisationId);
    }
    return jdbc.query("SELECT * FROM cohorts c WHERE c.organisation_id = ? AND "
        + VISIBLE_COHORT.formatted("c.cohort_id") + " ORDER BY c.name", COHORT, organisationId,
        userId, userId);
  }

  /** An admin places an accepted learner member into a cohort. */
  @Transactional
  public CohortEnrolment enrol(UUID userId, UUID organisationId, CohortEnrolRequest request) {
    requireAdmin(userId, organisationId);
    if (request == null || request.cohortId() == null || request.learnerId() == null) {
      throw bad("INVALID_REQUEST", "cohortId and learnerId are required");
    }
    final UUID programmeId = activeCohortProgramme(organisationId, request.cohortId());
    if (!hasActiveMembership(organisationId, "learner_id", request.learnerId(), "LEARNER")) {
      throw new OrganisationRequestException(409, "NOT_A_MEMBER",
          "The learner must accept a learner membership first");
    }
    UUID enrolmentId = UUID.randomUUID();
    try {
      jdbc.update("INSERT INTO cohort_enrolments (enrolment_id, organisation_id, cohort_id, "
          + "learner_id) VALUES (?, ?, ?, ?)", enrolmentId, organisationId, request.cohortId(),
          request.learnerId());
    } catch (DuplicateKeyException duplicate) {
      throw new OrganisationRequestException(409, "ALREADY_ENROLLED",
          "The learner is already in this cohort");
    }
    // Documented LearnerEnrolled fields plus additive programmeId / cohortId (CHG-052).
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("enrolmentId", enrolmentId);
    payload.put("learnerId", request.learnerId());
    payload.put("organisationId", organisationId);
    payload.put("academicYearId", null);
    payload.put("classId", null);
    payload.put("streamId", null);
    payload.put("programmeId", programmeId);
    payload.put("cohortId", request.cohortId());
    events.fact("LearnerEnrolled", "CohortEnrolment", enrolmentId, organisationId.toString(),
        clock.instant(), payload);
    return jdbc.queryForObject("SELECT * FROM cohort_enrolments WHERE enrolment_id = ?",
        ENROLMENT, enrolmentId);
  }

  /** Admins see all; educators the learners of cohorts they teach; learners their own. */
  public List<CohortEnrolment> listEnrolments(UUID userId, UUID organisationId) {
    requireMember(userId, organisationId);
    if (isAdmin(userId, organisationId)) {
      return jdbc.query("SELECT * FROM cohort_enrolments WHERE organisation_id = ? "
          + "ORDER BY created_at", ENROLMENT, organisationId);
    }
    return jdbc.query("""
        SELECT e.* FROM cohort_enrolments e WHERE e.organisation_id = ? AND e.status = 'ACTIVE'
          AND (EXISTS (SELECT 1 FROM cohort_assignments a WHERE a.cohort_id = e.cohort_id
                       AND a.educator_user_id = ? AND a.status = 'ACTIVE')
               OR EXISTS (SELECT 1 FROM memberships m WHERE m.organisation_id = e.organisation_id
                          AND m.learner_id = e.learner_id AND m.user_id = ?
                          AND m.status = 'ACTIVE'))
        ORDER BY e.created_at
        """, ENROLMENT, organisationId, userId, userId);
  }

  /** An admin assigns an accepted educator member to teach a subject to a cohort. */
  @Transactional
  public CohortAssignment assign(UUID userId, UUID organisationId, CohortAssignRequest request) {
    requireAdmin(userId, organisationId);
    if (request == null || request.cohortId() == null || request.educatorUserId() == null
        || request.subjectId() == null) {
      throw bad("INVALID_REQUEST", "cohortId, educatorUserId and subjectId are required");
    }
    final UUID programmeId = activeCohortProgramme(organisationId, request.cohortId());
    if (!hasActiveMembership(organisationId, "user_id", request.educatorUserId(), "EDUCATOR")) {
      throw new OrganisationRequestException(409, "NOT_A_MEMBER",
          "The educator must accept an educator membership first");
    }
    UUID assignmentId = UUID.randomUUID();
    try {
      jdbc.update("INSERT INTO cohort_assignments (assignment_id, organisation_id, cohort_id, "
          + "educator_user_id, subject_id) VALUES (?, ?, ?, ?, ?)", assignmentId, organisationId,
          request.cohortId(), request.educatorUserId(), request.subjectId());
    } catch (DuplicateKeyException duplicate) {
      throw new OrganisationRequestException(409, "ALREADY_ASSIGNED",
          "That educator already teaches that subject to this cohort");
    }
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("assignmentId", assignmentId);
    payload.put("organisationId", organisationId);
    payload.put("educatorUserId", request.educatorUserId());
    payload.put("subjectId", request.subjectId());
    payload.put("classId", null);
    payload.put("programmeId", programmeId);
    payload.put("cohortId", request.cohortId());
    events.fact("EducatorAssigned", "CohortAssignment", assignmentId, organisationId.toString(),
        clock.instant(), payload);
    return jdbc.queryForObject("SELECT * FROM cohort_assignments WHERE assignment_id = ?",
        assignment(userId), assignmentId);
  }

  /** Admins see all; educators their own; learners the educators of their own cohorts. */
  public List<CohortAssignment> listAssignments(UUID userId, UUID organisationId) {
    requireMember(userId, organisationId);
    if (isAdmin(userId, organisationId)) {
      return jdbc.query("SELECT * FROM cohort_assignments WHERE organisation_id = ? "
          + "ORDER BY created_at", assignment(userId), organisationId);
    }
    return jdbc.query("""
        SELECT a.* FROM cohort_assignments a WHERE a.organisation_id = ? AND a.status = 'ACTIVE'
          AND (a.educator_user_id = ? OR EXISTS (
            SELECT 1 FROM cohort_enrolments e JOIN memberships m
              ON m.organisation_id = e.organisation_id AND m.learner_id = e.learner_id
            WHERE e.cohort_id = a.cohort_id AND e.status = 'ACTIVE' AND m.user_id = ?
              AND m.status = 'ACTIVE'))
        ORDER BY a.created_at
        """, assignment(userId), organisationId, userId, userId);
  }

  private UUID activeCohortProgramme(UUID organisationId, UUID cohortId) {
    List<UUID> found = jdbc.queryForList("SELECT programme_id FROM cohorts WHERE cohort_id = ? "
        + "AND organisation_id = ? AND status = 'ACTIVE'", UUID.class, cohortId, organisationId);
    if (found.isEmpty()) {
      throw new OrganisationRequestException(404, "COHORT_NOT_FOUND", "Cohort not found");
    }
    return found.getFirst();
  }

  private void requireMember(UUID userId, UUID organisationId) {
    Integer live = jdbc.queryForObject("SELECT count(*) FROM memberships WHERE organisation_id = ? "
        + "AND user_id = ? AND status = 'ACTIVE'", Integer.class, organisationId, userId);
    if (live == null || live == 0) {
      throw new OrganisationRequestException(404, "NOT_FOUND", "Organisation not found");
    }
  }

  private void requireAdmin(UUID userId, UUID organisationId) {
    requireMember(userId, organisationId);
    if (!isAdmin(userId, organisationId)) {
      throw new OrganisationRequestException(403, "ADMIN_ONLY",
          "Only an organisation admin can do this");
    }
  }

  private boolean isAdmin(UUID userId, UUID organisationId) {
    return hasActiveMembership(organisationId, "user_id", userId, "ORG_ADMIN");
  }

  private boolean hasActiveMembership(UUID organisationId, String column, UUID id, String role) {
    Integer count = jdbc.queryForObject("SELECT count(*) FROM memberships WHERE "
        + "organisation_id = ? AND " + column + " = ? AND membership_role = ? "
        + "AND status = 'ACTIVE'", Integer.class, organisationId, id, role);
    return count != null && count > 0;
  }

  private static boolean validName(String name) {
    return name != null && !name.isBlank() && name.trim().length() <= 120;
  }

  private static OrganisationRequestException bad(String code, String message) {
    return new OrganisationRequestException(400, code, message);
  }
}
