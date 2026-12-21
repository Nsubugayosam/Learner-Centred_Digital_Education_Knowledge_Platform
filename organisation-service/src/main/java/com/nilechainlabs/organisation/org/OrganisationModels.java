package com.nilechainlabs.organisation.org;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Request and response shapes for organisations and memberships (SR-ORG-001/002/003). */
public final class OrganisationModels {
  private OrganisationModels() {}

  /** The creator is always the authenticated user and becomes the first ORG_ADMIN. */
  public record CreateRequest(String name, String organisationType, String country) {}

  /** LEARNER invitations name a learnerId; EDUCATOR / ORG_ADMIN invitations name a userId. */
  public record InviteRequest(String membershipRole, UUID learnerId, UUID userId) {}

  /** The invited person accepts (ACTIVE) or declines (DECLINED). */
  public record RespondRequest(String status) {}

  /** The caller's own live memberships in an organisation. */
  public record MyMembership(UUID membershipId, String membershipRole, String status) {}

  /** An organisation as seen by one of its members or invitees. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Organisation(UUID organisationId, String organisationType, String name,
      String status, String country, Instant createdAt, List<MyMembership> myMemberships) {}

  /** A membership as seen by an organisation admin or by the member themself. */
  @JsonInclude(JsonInclude.Include.NON_NULL)
  public record Membership(UUID membershipId, UUID organisationId, UUID userId, UUID learnerId,
      String membershipRole, String status, String endedReason, LocalDate startDate,
      LocalDate endDate, Instant createdAt) {}

  /** Minimal Organisation-owned membership context for platform account administration. */
  public record AccountMembership(UUID membershipId, UUID organisationId, String organisationName,
      String organisationType, String membershipRole, String status, LocalDate startDate,
      LocalDate endDate) {}

  public record AccountMembershipPage(List<AccountMembership> content, long totalElements,
      int page, int totalPages) {}
}
