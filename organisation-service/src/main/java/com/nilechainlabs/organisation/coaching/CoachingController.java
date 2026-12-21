package com.nilechainlabs.organisation.coaching;

import com.nilechainlabs.organisation.coaching.CoachingModels.CreateRequest;
import com.nilechainlabs.organisation.coaching.CoachingModels.Relationship;
import com.nilechainlabs.organisation.coaching.CoachingModels.UpdateRequest;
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
import org.springframework.web.bind.annotation.RestController;

/** HTTP surface for SR-ORG-005/006/007; identity always comes from the validated token. */
@RestController
@RequestMapping("/api/v1/organisations/coach-relationships")
public class CoachingController {
  private final CoachingService service;

  public CoachingController(CoachingService service) {
    this.service = service;
  }

  /** Tutor proposes a scoped relationship (requires the COACHING:CREATE authority). */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Relationship propose(JwtAuthenticationToken auth, @RequestBody CreateRequest request) {
    return service.propose(UserIdentity.userId(auth), request);
  }

  /** The caller's relationships, as tutor and as learner. */
  @GetMapping
  public List<Relationship> list(JwtAuthenticationToken auth) {
    return service.list(UserIdentity.userId(auth));
  }

  /** One relationship, visible only to its two parties. */
  @GetMapping("/{relationshipId}")
  public Relationship get(JwtAuthenticationToken auth, @PathVariable UUID relationshipId) {
    return service.get(UserIdentity.userId(auth), relationshipId);
  }

  /** The learner accepts (ACTIVE) or declines (DECLINED). */
  @PatchMapping("/{relationshipId}")
  public Relationship respond(JwtAuthenticationToken auth, @PathVariable UUID relationshipId,
      @RequestBody UpdateRequest request) {
    return service.respond(UserIdentity.userId(auth), relationshipId,
        request == null ? null : request.status());
  }

  /** Either party ends the relationship, revoking any access that depends on it. */
  @PostMapping("/{relationshipId}/end")
  public Relationship end(JwtAuthenticationToken auth, @PathVariable UUID relationshipId) {
    return service.end(UserIdentity.userId(auth), relationshipId);
  }
}
