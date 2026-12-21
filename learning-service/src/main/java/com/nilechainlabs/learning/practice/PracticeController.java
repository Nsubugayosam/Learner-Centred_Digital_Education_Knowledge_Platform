package com.nilechainlabs.learning.practice;

import static com.nilechainlabs.learning.security.UserIdentity.userId;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Documented practice commands plus FR-080 owner-only history/resume reads. */
@RestController
@RequestMapping("/api/v1/learning")
public class PracticeController {
  private final PracticeService practice;

  public PracticeController(PracticeService practice) {
    this.practice = practice;
  }

  @GetMapping("/practice-sets")
  public List<PracticeModels.SetView> sets(JwtAuthenticationToken auth,
      @RequestParam(required = false) UUID conceptId, @RequestParam(defaultValue = "20") int limit,
      @RequestParam(defaultValue = "0") int offset) {
    userId(auth);
    return practice.sets(conceptId, limit, offset);
  }

  @PostMapping("/practice-sets/{setId}/attempts")
  @ResponseStatus(HttpStatus.CREATED)
  public PracticeModels.Attempt start(JwtAuthenticationToken auth, @PathVariable UUID setId,
      @RequestBody(required = false) PracticeModels.Command command) {
    return practice.start(userId(auth), setId);
  }

  @GetMapping("/practice-attempts")
  public List<PracticeModels.Summary> history(JwtAuthenticationToken auth,
      @RequestParam(required = false) UUID practiceSetId,
      @RequestParam(defaultValue = "20") int limit,
      @RequestParam(defaultValue = "0") int offset) {
    return practice.history(userId(auth), practiceSetId, limit, offset);
  }

  @GetMapping("/practice-attempts/{id}")
  public PracticeModels.Attempt get(JwtAuthenticationToken auth, @PathVariable UUID id) {
    return practice.get(userId(auth), id);
  }

  @PostMapping("/practice-attempts/{id}/responses")
  @ResponseStatus(HttpStatus.CREATED)
  public PracticeModels.Answer respond(JwtAuthenticationToken auth, @PathVariable UUID id,
      @Valid @RequestBody PracticeModels.ResponseRequest request) {
    return practice.respond(userId(auth), id, request);
  }

  @PostMapping("/practice-attempts/{id}/complete")
  public PracticeModels.Attempt complete(JwtAuthenticationToken auth, @PathVariable UUID id,
      @RequestBody(required = false) PracticeModels.Command command) {
    return practice.complete(userId(auth), id);
  }
}
