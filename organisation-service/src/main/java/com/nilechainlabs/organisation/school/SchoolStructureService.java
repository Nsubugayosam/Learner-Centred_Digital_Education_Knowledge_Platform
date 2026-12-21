package com.nilechainlabs.organisation.school;

import com.nilechainlabs.organisation.school.SchoolModels.AcademicYear;
import com.nilechainlabs.organisation.school.SchoolModels.CreateAcademicYearRequest;
import com.nilechainlabs.organisation.school.SchoolModels.CreateOfferingRequest;
import com.nilechainlabs.organisation.school.SchoolModels.CreateStreamRequest;
import com.nilechainlabs.organisation.school.SchoolModels.SchoolClass;
import com.nilechainlabs.organisation.school.SchoolModels.Stream;
import com.nilechainlabs.organisation.school.SchoolModels.SubjectOffering;
import com.nilechainlabs.organisation.web.OrganisationRequestException;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Academic years, streams and subject offerings (FR-018, FR-020, FR-021; docs/platform/07
 * sections 26-29). Only an ACTIVE ORG_ADMIN of a SCHOOL creates them. Years and offerings are the
 * school's own structure, so any member may read them; streams are visible only for classes the
 * caller may already see. Nothing here publishes an event: no other service consumes them.
 */
@Service
public class SchoolStructureService {
  private static final RowMapper<AcademicYear> YEAR = (rs, row) -> new AcademicYear(
      rs.getObject("academic_year_id", UUID.class), rs.getObject("organisation_id", UUID.class),
      rs.getString("name"), rs.getObject("start_date", java.time.LocalDate.class),
      rs.getObject("end_date", java.time.LocalDate.class), rs.getString("status"));
  private static final RowMapper<Stream> STREAM = (rs, row) -> new Stream(
      rs.getObject("stream_id", UUID.class), rs.getObject("organisation_id", UUID.class),
      rs.getObject("class_id", UUID.class), rs.getString("name"), rs.getString("status"));
  private static final RowMapper<SubjectOffering> OFFERING = (rs, row) -> new SubjectOffering(
      rs.getObject("subject_offering_id", UUID.class), rs.getObject("organisation_id", UUID.class),
      rs.getObject("subject_id", UUID.class), rs.getObject("academic_year_id", UUID.class),
      rs.getString("status"));
  private final JdbcTemplate jdbc;
  private final SchoolService school;

  /** Reuses the school's membership and admin checks. */
  public SchoolStructureService(JdbcTemplate jdbc, SchoolService school) {
    this.jdbc = jdbc;
    this.school = school;
  }

  /** An admin adds an academic year with a valid date range and a name unique in the school. */
  @Transactional
  public AcademicYear createYear(UUID userId, UUID organisationId,
      CreateAcademicYearRequest request) {
    school.requireSchoolAdmin(userId, organisationId);
    if (request == null || !validName(request.name())) {
      throw SchoolService.bad("INVALID_NAME", "name is required (1-60 characters)");
    }
    if (request.startDate() == null || request.endDate() == null
        || !request.endDate().isAfter(request.startDate())) {
      throw SchoolService.bad("INVALID_DATES",
          "startDate and endDate are required, end after start");
    }
    UUID id = UUID.randomUUID();
    try {
      jdbc.update("INSERT INTO academic_years (academic_year_id, organisation_id, name, start_date,"
          + " end_date) VALUES (?, ?, ?, ?, ?)", id, organisationId, request.name().trim(),
          request.startDate(), request.endDate());
    } catch (DuplicateKeyException duplicate) {
      throw new OrganisationRequestException(409, "ACADEMIC_YEAR_EXISTS",
          "An academic year with that name already exists");
    }
    return jdbc.queryForObject("SELECT * FROM academic_years WHERE academic_year_id = ?", YEAR,
        id);
  }

  /** Any member sees the school's academic years. */
  public List<AcademicYear> listYears(UUID userId, UUID organisationId) {
    school.requireMember(userId, organisationId);
    return jdbc.query("SELECT * FROM academic_years WHERE organisation_id = ? "
        + "ORDER BY start_date DESC, name", YEAR, organisationId);
  }

  /** An admin adds a stream to an active class. */
  @Transactional
  public Stream createStream(UUID userId, UUID organisationId, CreateStreamRequest request) {
    school.requireSchoolAdmin(userId, organisationId);
    if (request == null || request.classId() == null || !validName(request.name())) {
      throw SchoolService.bad("INVALID_REQUEST", "classId and name (1-60 characters) are required");
    }
    school.requireActiveClass(organisationId, request.classId());
    UUID id = UUID.randomUUID();
    try {
      jdbc.update("INSERT INTO streams (stream_id, organisation_id, class_id, name) "
          + "VALUES (?, ?, ?, ?)", id, organisationId, request.classId(), request.name().trim());
    } catch (DuplicateKeyException duplicate) {
      throw new OrganisationRequestException(409, "STREAM_EXISTS",
          "That class already has a stream with that name");
    }
    return jdbc.queryForObject("SELECT * FROM streams WHERE stream_id = ?", STREAM, id);
  }

  /** Streams of the classes the caller may see, optionally for one class. */
  public List<Stream> listStreams(UUID userId, UUID organisationId, UUID classId) {
    List<UUID> visible = school.listClasses(userId, organisationId).stream()
        .map(SchoolClass::classId).filter(id -> classId == null || id.equals(classId)).toList();
    if (visible.isEmpty()) {
      return List.of();
    }
    return jdbc.query("SELECT * FROM streams WHERE organisation_id = ? AND class_id = ANY (?) "
        + "ORDER BY name", STREAM, organisationId, visible.toArray(UUID[]::new));
  }

  /** An admin records that the school offers a subject, in every year or in one active year. */
  @Transactional
  public SubjectOffering createOffering(UUID userId, UUID organisationId,
      CreateOfferingRequest request) {
    school.requireSchoolAdmin(userId, organisationId);
    if (request == null || request.subjectId() == null) {
      throw SchoolService.bad("INVALID_REQUEST", "subjectId is required");
    }
    if (request.academicYearId() != null) {
      school.requireActiveYear(organisationId, request.academicYearId());
    }
    UUID id = UUID.randomUUID();
    try {
      jdbc.update("INSERT INTO subject_offerings (subject_offering_id, organisation_id, subject_id,"
          + " academic_year_id) VALUES (?, ?, ?, ?)", id, organisationId, request.subjectId(),
          request.academicYearId());
    } catch (DuplicateKeyException duplicate) {
      throw new OrganisationRequestException(409, "ALREADY_OFFERED",
          "The school already offers that subject for that year");
    }
    return jdbc.queryForObject("SELECT * FROM subject_offerings WHERE subject_offering_id = ?",
        OFFERING, id);
  }

  /** Any member sees what the school offers. */
  public List<SubjectOffering> listOfferings(UUID userId, UUID organisationId) {
    school.requireMember(userId, organisationId);
    return jdbc.query("SELECT * FROM subject_offerings WHERE organisation_id = ? "
        + "ORDER BY created_at", OFFERING, organisationId);
  }

  private static boolean validName(String name) {
    return name != null && !name.isBlank() && name.trim().length() <= 60;
  }
}
