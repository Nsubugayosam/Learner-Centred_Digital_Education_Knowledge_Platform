package com.nilechainlabs.organisation.org;

import com.nilechainlabs.organisation.org.OrganisationModels.CreateRequest;
import com.nilechainlabs.organisation.org.OrganisationModels.AccountMembershipPage;
import com.nilechainlabs.organisation.org.OrganisationModels.InviteRequest;
import com.nilechainlabs.organisation.org.OrganisationModels.Membership;
import com.nilechainlabs.organisation.org.OrganisationModels.Organisation;
import com.nilechainlabs.organisation.org.OrganisationModels.RespondRequest;
import com.nilechainlabs.organisation.security.UserIdentity;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Documented organisation and membership API (docs/platform/08 sections 12-13). */
@RestController
@RequestMapping("/api/v1/organisations")
public class OrganisationController {
  private final OrganisationService service;

  public OrganisationController(OrganisationService service) {
    this.service = service;
  }

  /** Requires ORGANISATION:CREATE; the caller becomes the first admin. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Organisation create(JwtAuthenticationToken auth, @RequestBody CreateRequest request) {
    return service.create(UserIdentity.userId(auth), request);
  }

  /** Organisations where the caller is a member or has a pending invitation. */
  @GetMapping
  public List<Organisation> listMine(JwtAuthenticationToken auth) {
    return service.listMine(UserIdentity.userId(auth));
  }

  /** Platform account context only; global role and USER:VIEW are enforced by SecurityConfig. */
  @GetMapping("/memberships/by-user/{userId}")
  public AccountMembershipPage listForPlatformAccount(@PathVariable UUID userId,
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
    return service.listForPlatformAccount(userId, page, size);
  }

  /** One organisation; non-members receive 404. */
  @GetMapping("/{organisationId}")
  public Organisation get(JwtAuthenticationToken auth, @PathVariable UUID organisationId) {
    return service.get(UserIdentity.userId(auth), organisationId);
  }

  /** Admin-only invitation of a learner, educator or admin. */
  @PostMapping("/{organisationId}/memberships")
  @ResponseStatus(HttpStatus.CREATED)
  public Membership invite(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @RequestBody InviteRequest request) {
    return service.invite(UserIdentity.userId(auth), organisationId, request);
  }

  /** Admins see all memberships; other members see only their own. */
  @GetMapping("/{organisationId}/memberships")
  public List<Membership> listMembers(JwtAuthenticationToken auth,
      @PathVariable UUID organisationId) {
    return service.listMembers(UserIdentity.userId(auth), organisationId);
  }

  /** One membership, for admins and the member themself. */
  @GetMapping("/{organisationId}/memberships/{membershipId}")
  public Membership getMembership(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @PathVariable UUID membershipId) {
    return service.getMembership(UserIdentity.userId(auth), organisationId, membershipId);
  }

  /** The invited person accepts (ACTIVE) or declines (DECLINED). */
  @PatchMapping("/{organisationId}/memberships/{membershipId}")
  public Membership respond(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @PathVariable UUID membershipId, @RequestBody RespondRequest request) {
    return service.respond(UserIdentity.userId(auth), organisationId, membershipId,
        request == null ? null : request.status());
  }

  /** The member leaves or an admin removes them. */
  @PostMapping("/{organisationId}/memberships/{membershipId}/end")
  public Membership end(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @PathVariable UUID membershipId) {
    return service.end(UserIdentity.userId(auth), organisationId, membershipId);
  }
}
