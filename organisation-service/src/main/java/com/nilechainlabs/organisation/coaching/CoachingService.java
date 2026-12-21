package com.nilechainlabs.organisation.coaching;

import com.nilechainlabs.organisation.coaching.CoachingModels.CreateRequest;
import com.nilechainlabs.organisation.coaching.CoachingModels.Relationship;
import com.nilechainlabs.organisation.kafka.OrganisationEventWriter;
import com.nilechainlabs.organisation.service.CurrentLearner;
import com.nilechainlabs.organisation.web.OrganisationRequestException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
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
 * Coaching relationships (SR-ORG-005/006/007; architecture docs 06 sections 29-30, 10 sections
 * 17-18 and 49-50).
 *
 * <p>A relationship is never effective because one party submitted the other's id: the tutor
 * proposes, only the learner can accept, and only an ACTIVE, unexpired relationship is an
 * authorised relationship. It is always scoped to a subject. Either party can end it. Facts are
 * published through the transactional outbox; a proposal publishes nothing because it
 * authorises nothing.
 */
@Service
public class CoachingService {
  private static final int MAX_LIST = 100;
  private static final RowMapper<Relationship> MAPPER = CoachingService::map;
  private final JdbcTemplate jdbc;
  private final CurrentLearner currentLearner;
  private final OrganisationEventWriter events;
  private final Clock clock;

  /** Wires the owning-schema database, learner projection, outbox writer and time source. */
  public CoachingService(JdbcTemplate jdbc, CurrentLearner currentLearner,
      OrganisationEventWriter events, Clock clock) {
    this.jdbc = jdbc;
    this.currentLearner = currentLearner;
    this.events = events;
    this.clock = clock;
  }

  /** A tutor proposes a scoped relationship; it stays PENDING until the learner accepts. */
  @Transactional
  public Relationship propose(UUID tutorUserId, CreateRequest request) {
    if (request == null || request.learnerId() == null || request.subjectId() == null) {
      throw new OrganisationRequestException(400, "INVALID_REQUEST",
          "learnerId and subjectId required");
    }
    if (request.endDate() != null && !request.endDate().isAfter(today())) {
      throw new OrganisationRequestException(400, "INVALID_END_DATE",
          "endDate must be in the future");
    }
    Integer known = jdbc.queryForObject(
        "SELECT count(*) FROM learner_projections WHERE learner_id = ?", Integer.class,
        request.learnerId());
    if (known == null || known == 0) {
      throw new OrganisationRequestException(404, "LEARNER_NOT_FOUND", "Learner not available");
    }
    Integer own = jdbc.queryForObject(
        "SELECT count(*) FROM learner_projections WHERE user_id = ? AND learner_id = ?",
        Integer.class, tutorUserId, request.learnerId());
    if (own != null && own > 0) {
      throw new OrganisationRequestException(400, "SELF_COACHING", "You cannot coach yourself");
    }
    UUID id = UUID.randomUUID();
    try {
      jdbc.update("""
          INSERT INTO coaching_relationships
            (relationship_id, learner_id, tutor_user_id, subject_id, end_date)
          VALUES (?, ?, ?, ?, ?)
          """, id, request.learnerId(), tutorUserId, request.subjectId(), request.endDate());
    } catch (DuplicateKeyException duplicate) {
      throw new OrganisationRequestException(409, "RELATIONSHIP_EXISTS",
          "A live relationship for this learner and subject already exists");
    }
    return label(tutorUserId, load(id));
  }

  /** The learner accepts or declines; nobody else can, and only from PENDING. */
  @Transactional
  public Relationship respond(UUID userId, UUID relationshipId, String status) {
    Relationship relationship = visibleTo(userId, relationshipId);
    if (!isLearner(userId, relationship)) {
      throw new OrganisationRequestException(403, "LEARNER_ONLY",
          "Only the learner can accept or decline");
    }
    if (!"ACTIVE".equals(status) && !"DECLINED".equals(status)) {
      throw new OrganisationRequestException(400, "INVALID_STATUS",
          "status must be ACTIVE or DECLINED");
    }
    if (status.equals(relationship.status())) {
      return label(userId, relationship);
    }
    if (!"PENDING".equals(relationship.status())) {
      throw new OrganisationRequestException(409, "INVALID_TRANSITION",
          "Only a pending relationship can be answered");
    }
    if (relationship.endDate() != null && !relationship.endDate().isAfter(today())) {
      throw new OrganisationRequestException(409, "EXPIRED", "This request has expired");
    }
    Instant now = clock.instant();
    if ("DECLINED".equals(status)) {
      jdbc.update("""
          UPDATE coaching_relationships SET status = 'DECLINED', updated_at = ?
          WHERE relationship_id = ? AND status = 'PENDING'
          """, Timestamp.from(now), relationshipId);
      return label(userId, load(relationshipId));
    }
    int changed = jdbc.update("""
        UPDATE coaching_relationships SET status = 'ACTIVE', start_date = ?, accepted_at = ?,
          updated_at = ? WHERE relationship_id = ? AND status = 'PENDING'
        """, today(), Timestamp.from(now), Timestamp.from(now), relationshipId);
    if (changed == 1) {
      events.fact("CoachRelationshipCreated", "CoachingRelationship", relationshipId, now,
          createdPayload(load(relationshipId)));
    }
    return label(userId, load(relationshipId));
  }

  /** Either party ends it; ending an ACTIVE relationship revokes access (SR-ORG-007). */
  @Transactional
  public Relationship end(UUID userId, UUID relationshipId) {
    Relationship relationship = visibleTo(userId, relationshipId);
    if ("ENDED".equals(relationship.status()) || "DECLINED".equals(relationship.status())) {
      return label(userId, relationship);
    }
    String reason = isLearner(userId, relationship) ? "LEARNER_ENDED" : "TUTOR_ENDED";
    endLive(relationshipId, reason, relationship.status());
    return label(userId, load(relationshipId));
  }

  /** Ends every ACTIVE relationship past its end date; returns how many it ended. */
  @Transactional
  public int expireDue() {
    List<UUID> due = jdbc.queryForList("""
        SELECT relationship_id FROM coaching_relationships
        WHERE status = 'ACTIVE' AND end_date IS NOT NULL AND end_date <= ?
        ORDER BY end_date LIMIT 500 FOR UPDATE SKIP LOCKED
        """, UUID.class, today());
    for (UUID id : due) {
      endLive(id, "EXPIRED", "ACTIVE");
    }
    return due.size();
  }

  /** Lists the caller's relationships as tutor and, if they have a profile, as learner. */
  public List<Relationship> list(UUID userId) {
    UUID learnerId = learnerIdOrNull(userId);
    return jdbc.query("""
        SELECT * FROM coaching_relationships
        WHERE tutor_user_id = ? OR learner_id = ?
        ORDER BY created_at DESC, relationship_id DESC LIMIT ?
        """, MAPPER, userId, learnerId, MAX_LIST).stream()
        .map(item -> label(userId, item)).toList();
  }

  /** Returns a relationship only to its two parties; everyone else gets the same 404. */
  public Relationship get(UUID userId, UUID relationshipId) {
    return label(userId, visibleTo(userId, relationshipId));
  }

  private static Relationship label(UUID userId, Relationship relationship) {
    return relationship.viewedBy(!relationship.tutorUserId().equals(userId));
  }

  private void endLive(UUID id, String reason, String previousStatus) {
    Instant now = clock.instant();
    int changed = jdbc.update("""
        UPDATE coaching_relationships SET status = 'ENDED', ended_reason = ?, ended_at = ?,
          updated_at = ? WHERE relationship_id = ? AND status IN ('PENDING', 'ACTIVE')
        """, reason, Timestamp.from(now), Timestamp.from(now), id);
    if (changed == 1 && "ACTIVE".equals(previousStatus)) {
      events.fact("CoachRelationshipEnded", "CoachingRelationship", id, now,
          endedPayload(load(id), reason));
    }
  }

  /** Field names follow the documented CoachRelationshipCreated contract (docs/platform/09). */
  private Map<String, Object> createdPayload(Relationship r) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("coachRelationshipId", r.relationshipId());
    payload.put("learnerId", r.learnerId());
    payload.put("coachUserId", r.tutorUserId());
    payload.put("organisationId", null);
    payload.put("subjectId", r.subjectId());
    payload.put("status", "ACTIVE");
    payload.put("startsAt", r.acceptedAt().toString());
    payload.put("endsAt", r.endDate() == null ? null
        : r.endDate().atStartOfDay(ZoneOffset.UTC).toInstant().toString());
    return payload;
  }

  /**
   * The documented CoachRelationshipEnded fields, plus two additive ones (subjectId, reason) so a
   * consumer can revoke even before it has seen the Created fact. Additive fields keep version 1.
   */
  private Map<String, Object> endedPayload(Relationship r, String reason) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("coachRelationshipId", r.relationshipId());
    payload.put("learnerId", r.learnerId());
    payload.put("coachUserId", r.tutorUserId());
    payload.put("endedAt", r.endedAt().toString());
    payload.put("subjectId", r.subjectId());
    payload.put("reason", reason);
    return payload;
  }

  private Relationship visibleTo(UUID userId, UUID relationshipId) {
    Relationship relationship = jdbc.query(
        "SELECT * FROM coaching_relationships WHERE relationship_id = ?", MAPPER, relationshipId)
        .stream().findFirst().orElse(null);
    boolean party = relationship != null && (relationship.tutorUserId().equals(userId)
        || isLearner(userId, relationship));
    if (!party) {
      throw new OrganisationRequestException(404, "NOT_FOUND", "Relationship not found");
    }
    return relationship;
  }

  private boolean isLearner(UUID userId, Relationship relationship) {
    UUID learnerId = learnerIdOrNull(userId);
    return learnerId != null && learnerId.equals(relationship.learnerId());
  }

  private UUID learnerIdOrNull(UUID userId) {
    try {
      return currentLearner.learnerFor(userId);
    } catch (OrganisationRequestException notProjected) {
      return null;
    }
  }

  private Relationship load(UUID id) {
    return jdbc.queryForObject(
        "SELECT * FROM coaching_relationships WHERE relationship_id = ?", MAPPER, id);
  }

  private LocalDate today() {
    return LocalDate.now(clock.withZone(ZoneOffset.UTC));
  }

  private static Relationship map(ResultSet rs, int row) throws SQLException {
    return new Relationship(rs.getObject("relationship_id", UUID.class),
        rs.getObject("learner_id", UUID.class), rs.getObject("tutor_user_id", UUID.class),
        rs.getObject("subject_id", UUID.class), rs.getString("status"),
        rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class),
        rs.getString("ended_reason"), rs.getTimestamp("created_at").toInstant(),
        instant(rs.getTimestamp("accepted_at")), instant(rs.getTimestamp("ended_at")), null);
  }

  private static Instant instant(Timestamp timestamp) {
    return timestamp == null ? null : timestamp.toInstant();
  }
}
