package com.nilechainlabs.organisation.org;

import com.nilechainlabs.organisation.kafka.OrganisationEventWriter;
import com.nilechainlabs.organisation.org.OrganisationModels.CreateRequest;
import com.nilechainlabs.organisation.org.OrganisationModels.AccountMembership;
import com.nilechainlabs.organisation.org.OrganisationModels.AccountMembershipPage;
import com.nilechainlabs.organisation.org.OrganisationModels.InviteRequest;
import com.nilechainlabs.organisation.org.OrganisationModels.Membership;
import com.nilechainlabs.organisation.org.OrganisationModels.MyMembership;
import com.nilechainlabs.organisation.org.OrganisationModels.Organisation;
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
import java.util.Set;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Organisations and memberships (SR-ORG-001/002/003; docs/platform/07 sections 21-24).
 *
 * <p>Access is by relationship, never by role alone (AGENTS.md sections 86/88): creating an
 * organisation needs {@code ORGANISATION:CREATE}, but everything inside one needs an ACTIVE
 * membership in it, and administering it needs an ACTIVE ORG_ADMIN membership. An invitation is
 * not a membership until the invited person accepts it. A learner's membership never owns or
 * changes the learner profile; ending it leaves the learner untouched.
 */
@Service
public class OrganisationService {
  private static final Set<String> TYPES =
      Set.of("SCHOOL", "COACHING_CENTRE", "ACADEMY", "EDUCATIONAL_PROGRAMME");
  private static final Set<String> ROLES = Set.of("LEARNER", "EDUCATOR", "ORG_ADMIN");
  private static final String LIVE = "('INVITED', 'PENDING', 'ACTIVE', 'SUSPENDED')";
  private static final RowMapper<Membership> MEMBERSHIP = OrganisationService::membership;
  private final JdbcTemplate jdbc;
  private final OrganisationEventWriter events;
  private final Clock clock;

  /** Wires the owning-schema database, outbox writer and time source. */
  public OrganisationService(JdbcTemplate jdbc, OrganisationEventWriter events, Clock clock) {
    this.jdbc = jdbc;
    this.events = events;
    this.clock = clock;
  }

  /** Creates an organisation; the creator becomes its first ACTIVE ORG_ADMIN. */
  @Transactional
  public Organisation create(UUID userId, CreateRequest request) {
    if (request == null || request.name() == null || request.name().isBlank()
        || request.name().trim().length() > 200) {
      throw bad("INVALID_NAME", "name is required (1-200 characters)");
    }
    if (request.organisationType() == null || !TYPES.contains(request.organisationType())) {
      throw bad("INVALID_TYPE", "organisationType must be a supported type");
    }
    if (request.country() != null && request.country().length() > 64) {
      throw bad("INVALID_COUNTRY", "country is too long");
    }
    UUID organisationId = UUID.randomUUID();
    Instant now = clock.instant();
    jdbc.update("""
        INSERT INTO organisations
          (organisation_id, organisation_type, name, country, created_by_user_id)
        VALUES (?, ?, ?, ?, ?)
        """, organisationId, request.organisationType(), request.name().trim(), request.country(),
        userId);
    events.fact("OrganisationCreated", "Organisation", organisationId, organisationId.toString(),
        now, Map.of(
        "organisationId", organisationId, "organisationType", request.organisationType(),
        "status", "ACTIVE"));
    UUID membershipId = UUID.randomUUID();
    jdbc.update("""
        INSERT INTO memberships (membership_id, organisation_id, user_id, membership_role, status,
          invited_by_user_id, start_date)
        VALUES (?, ?, ?, 'ORG_ADMIN', 'ACTIVE', ?, ?)
        """, membershipId, organisationId, userId, userId, today());
    events.fact("MembershipCreated", "Membership", membershipId, organisationId.toString(), now,
        createdPayload(loadMembership(membershipId)));
    return get(userId, organisationId);
  }

  /** Organisations in which the caller has a live membership or a pending invitation. */
  public List<Organisation> listMine(UUID userId) {
    List<UUID> ids = jdbc.queryForList("SELECT DISTINCT o.organisation_id FROM organisations o "
        + "JOIN memberships m ON m.organisation_id = o.organisation_id "
        + "WHERE m.user_id = ? AND m.status IN " + LIVE, UUID.class, userId);
    return ids.stream().map(id -> get(userId, id)).toList();
  }

  /** One organisation, visible only to its members and invitees. */
  public Organisation get(UUID userId, UUID organisationId) {
    List<MyMembership> mine = jdbc.query("SELECT membership_id, membership_role, status "
        + "FROM memberships WHERE organisation_id = ? AND user_id = ? AND status IN " + LIVE
        + " ORDER BY created_at", (rs, row) -> new MyMembership(
            rs.getObject("membership_id", UUID.class), rs.getString("membership_role"),
            rs.getString("status")), organisationId, userId);
    if (mine.isEmpty()) {
      throw notFound();
    }
    return jdbc.queryForObject("SELECT * FROM organisations WHERE organisation_id = ?",
        (rs, row) -> new Organisation(rs.getObject("organisation_id", UUID.class),
            rs.getString("organisation_type"), rs.getString("name"), rs.getString("status"),
            rs.getString("country"), rs.getTimestamp("created_at").toInstant(), mine),
        organisationId);
  }

  /** An ORG_ADMIN invites a learner (by learnerId) or an educator / admin (by userId). */
  @Transactional
  public Membership invite(UUID userId, UUID organisationId, InviteRequest request) {
    requireAdmin(userId, organisationId);
    if (request == null || request.membershipRole() == null
        || !ROLES.contains(request.membershipRole())) {
      throw bad("INVALID_ROLE", "membershipRole must be LEARNER, EDUCATOR or ORG_ADMIN");
    }
    UUID inviteeUser;
    UUID learnerId = null;
    if ("LEARNER".equals(request.membershipRole())) {
      if (request.learnerId() == null || request.userId() != null) {
        throw bad("INVALID_INVITEE", "A learner invitation names a learnerId only");
      }
      List<UUID> users = jdbc.queryForList(
          "SELECT user_id FROM learner_projections WHERE learner_id = ?", UUID.class,
          request.learnerId());
      if (users.isEmpty()) {
        throw new OrganisationRequestException(404, "LEARNER_NOT_FOUND", "Learner not available");
      }
      inviteeUser = users.getFirst();
      learnerId = request.learnerId();
    } else {
      if (request.userId() == null || request.learnerId() != null) {
        throw bad("INVALID_INVITEE", "An educator or admin invitation names a userId only");
      }
      inviteeUser = request.userId();
    }
    UUID membershipId = UUID.randomUUID();
    try {
      jdbc.update("""
          INSERT INTO memberships (membership_id, organisation_id, user_id, learner_id,
            membership_role, status, invited_by_user_id)
          VALUES (?, ?, ?, ?, ?, 'INVITED', ?)
          """, membershipId, organisationId, inviteeUser, learnerId, request.membershipRole(),
          userId);
    } catch (DuplicateKeyException duplicate) {
      throw new OrganisationRequestException(409, "MEMBERSHIP_EXISTS",
          "This person already has a live membership with that role");
    }
    return loadMembership(membershipId);
  }

  /** Admins see every membership; any other member sees only their own. */
  public List<Membership> listMembers(UUID userId, UUID organisationId) {
    get(userId, organisationId);
    if (isAdmin(userId, organisationId)) {
      return jdbc.query("SELECT * FROM memberships WHERE organisation_id = ? "
          + "ORDER BY created_at, membership_id LIMIT 500", MEMBERSHIP, organisationId);
    }
    return jdbc.query("SELECT * FROM memberships WHERE organisation_id = ? AND user_id = ? "
        + "ORDER BY created_at, membership_id", MEMBERSHIP, organisationId, userId);
  }

  /** Read-only account context; the controller/security chain restricts this to platform admins. */
  public AccountMembershipPage listForPlatformAccount(UUID userId, int page, int size) {
    if (page < 0 || size < 1 || size > 100) {
      throw bad("INVALID_PAGE", "page must be nonnegative and size must be 1-100");
    }
    long total = jdbc.queryForObject("SELECT count(*) FROM memberships WHERE user_id = ?",
        Long.class, userId);
    List<AccountMembership> content = jdbc.query("""
        SELECT m.membership_id, m.organisation_id, o.name, o.organisation_type,
               m.membership_role, m.status, m.start_date, m.end_date
        FROM memberships m JOIN organisations o ON o.organisation_id = m.organisation_id
        WHERE m.user_id = ?
        ORDER BY m.created_at DESC, m.membership_id DESC LIMIT ? OFFSET ?
        """, (rs, rowNum) -> new AccountMembership(
        rs.getObject("membership_id", UUID.class), rs.getObject("organisation_id", UUID.class),
        rs.getString("name"), rs.getString("organisation_type"),
        rs.getString("membership_role"), rs.getString("status"),
        rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class)),
        userId, size, (long) page * size);
    return new AccountMembershipPage(content, total, page, (int) ((total + size - 1) / size));
  }

  /** One membership, visible to organisation admins and to the member themself. */
  public Membership getMembership(UUID userId, UUID organisationId, UUID membershipId) {
    return visibleMembership(userId, organisationId, membershipId);
  }

  /** Only the invited person can accept or decline, and only an INVITED membership. */
  @Transactional
  public Membership respond(UUID userId, UUID organisationId, UUID membershipId, String status) {
    Membership membership = visibleMembership(userId, organisationId, membershipId);
    if (!membership.userId().equals(userId)) {
      throw new OrganisationRequestException(403, "INVITEE_ONLY",
          "Only the invited person can accept or decline");
    }
    if (!"ACTIVE".equals(status) && !"DECLINED".equals(status)) {
      throw bad("INVALID_STATUS", "status must be ACTIVE or DECLINED");
    }
    if ("ACTIVE".equals(status) && "ACTIVE".equals(membership.status())) {
      return membership;
    }
    if (!"INVITED".equals(membership.status())) {
      throw new OrganisationRequestException(409, "INVALID_TRANSITION",
          "Only an invitation can be answered");
    }
    Instant now = clock.instant();
    if ("DECLINED".equals(status)) {
      jdbc.update("UPDATE memberships SET status = 'ENDED', ended_reason = 'DECLINED', "
          + "updated_at = ? WHERE membership_id = ? AND status = 'INVITED'",
          Timestamp.from(now), membershipId);
      return loadMembership(membershipId);
    }
    int changed = jdbc.update("UPDATE memberships SET status = 'ACTIVE', start_date = ?, "
        + "updated_at = ? WHERE membership_id = ? AND status = 'INVITED'",
        today(), Timestamp.from(now), membershipId);
    if (changed == 1) {
      events.fact("MembershipCreated", "Membership", membershipId, organisationId.toString(),
          now, createdPayload(loadMembership(membershipId)));
    }
    return loadMembership(membershipId);
  }

  /** The member leaves, or an admin removes them; the last active admin can do neither. */
  @Transactional
  public Membership end(UUID userId, UUID organisationId, UUID membershipId) {
    Membership membership = visibleMembership(userId, organisationId, membershipId);
    if ("ENDED".equals(membership.status()) || "COMPLETED".equals(membership.status())) {
      return membership;
    }
    boolean self = membership.userId().equals(userId);
    if (!self && !isAdmin(userId, organisationId)) {
      throw new OrganisationRequestException(403, "ADMIN_ONLY", "Only an admin can remove others");
    }
    if ("ORG_ADMIN".equals(membership.membershipRole()) && "ACTIVE".equals(membership.status())) {
      // Serialise concurrent removals so two admins cannot each remove the other.
      jdbc.queryForList("SELECT membership_id FROM memberships WHERE organisation_id = ? "
          + "AND membership_role = 'ORG_ADMIN' AND status = 'ACTIVE' FOR UPDATE", UUID.class,
          organisationId);
      Integer admins = jdbc.queryForObject("SELECT count(*) FROM memberships WHERE "
          + "organisation_id = ? AND membership_role = 'ORG_ADMIN' AND status = 'ACTIVE'",
          Integer.class, organisationId);
      if (admins != null && admins <= 1) {
        throw new OrganisationRequestException(409, "LAST_ADMIN",
            "An organisation must keep at least one active admin");
      }
    }
    String reason = self ? ("INVITED".equals(membership.status()) ? "DECLINED" : "MEMBER_LEFT")
        : "REMOVED";
    Instant now = clock.instant();
    int changed = jdbc.update("UPDATE memberships SET status = 'ENDED', ended_reason = ?, "
        + "end_date = ?, updated_at = ? WHERE membership_id = ? AND status IN " + LIVE,
        reason, today(), Timestamp.from(now), membershipId);
    if (changed == 1 && "ACTIVE".equals(membership.status())) {
      Map<String, Object> payload = new LinkedHashMap<>();
      payload.put("membershipId", membershipId);
      payload.put("organisationId", organisationId);
      payload.put("learnerId", membership.learnerId());
      payload.put("endedAt", now.toString());
      payload.put("userId", membership.userId());
      payload.put("membershipRole", membership.membershipRole());
      payload.put("reason", reason);
      events.fact("MembershipEnded", "Membership", membershipId, organisationId.toString(), now,
          payload);
      // Belonging ends, so does everything that depended on it (consumers revoke the same way,
      // from MembershipEnded, keyed by organisation so it arrives after the facts it revokes).
      if ("LEARNER".equals(membership.membershipRole())) {
        for (String table : new String[] {"enrolments", "cohort_enrolments"}) {
          jdbc.update("UPDATE " + table + " SET status = 'ENDED', ended_at = ? "
              + "WHERE organisation_id = ? AND learner_id = ? AND status = 'ACTIVE'",
              Timestamp.from(now), organisationId, membership.learnerId());
        }
      } else if ("EDUCATOR".equals(membership.membershipRole())) {
        for (String table : new String[] {"educator_assignments", "cohort_assignments"}) {
          jdbc.update("UPDATE " + table + " SET status = 'ENDED', ended_at = ? WHERE "
              + "organisation_id = ? AND educator_user_id = ? AND status = 'ACTIVE'",
              Timestamp.from(now), organisationId, membership.userId());
        }
      }
    }
    return loadMembership(membershipId);
  }

  /** The documented MembershipCreated fields (docs/platform/09 section 66). */
  private Map<String, Object> createdPayload(Membership m) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("membershipId", m.membershipId());
    payload.put("organisationId", m.organisationId());
    payload.put("userId", m.userId());
    payload.put("learnerId", m.learnerId());
    payload.put("membershipRole", m.membershipRole());
    payload.put("status", "ACTIVE");
    return payload;
  }

  private Membership visibleMembership(UUID userId, UUID organisationId, UUID membershipId) {
    get(userId, organisationId);
    Membership membership = jdbc.query("SELECT * FROM memberships WHERE membership_id = ? "
        + "AND organisation_id = ?", MEMBERSHIP, membershipId, organisationId).stream()
        .findFirst().orElse(null);
    if (membership == null
        || !(membership.userId().equals(userId) || isAdmin(userId, organisationId))) {
      throw notFound();
    }
    return membership;
  }

  private void requireAdmin(UUID userId, UUID organisationId) {
    get(userId, organisationId);
    if (!isAdmin(userId, organisationId)) {
      throw new OrganisationRequestException(403, "ADMIN_ONLY",
          "Only an organisation admin can do this");
    }
  }

  private boolean isAdmin(UUID userId, UUID organisationId) {
    Integer count = jdbc.queryForObject("SELECT count(*) FROM memberships WHERE "
        + "organisation_id = ? AND user_id = ? AND membership_role = 'ORG_ADMIN' "
        + "AND status = 'ACTIVE'", Integer.class, organisationId, userId);
    return count != null && count > 0;
  }

  private Membership loadMembership(UUID membershipId) {
    return jdbc.queryForObject("SELECT * FROM memberships WHERE membership_id = ?", MEMBERSHIP,
        membershipId);
  }

  private LocalDate today() {
    return LocalDate.now(clock.withZone(ZoneOffset.UTC));
  }

  private static OrganisationRequestException bad(String code, String message) {
    return new OrganisationRequestException(400, code, message);
  }

  private static OrganisationRequestException notFound() {
    return new OrganisationRequestException(404, "NOT_FOUND", "Organisation not found");
  }

  private static Membership membership(ResultSet rs, int row) throws SQLException {
    return new Membership(rs.getObject("membership_id", UUID.class),
        rs.getObject("organisation_id", UUID.class), rs.getObject("user_id", UUID.class),
        rs.getObject("learner_id", UUID.class), rs.getString("membership_role"),
        rs.getString("status"), rs.getString("ended_reason"),
        rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class),
        rs.getTimestamp("created_at").toInstant());
  }
}
