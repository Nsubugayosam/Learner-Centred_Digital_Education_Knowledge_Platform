package com.nilechainlabs.progress.access;

import com.nilechainlabs.progress.progress.ConceptProgressModels.Progress;
import com.nilechainlabs.progress.security.UserIdentity;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Roadmap section 82: "View Relevant Progress" for a tutor, limited to the relationship scope. */
@RestController
@RequestMapping("/api/v1/progress/learners")
public class TutorProgressController {
  private final CoachingAccessService access;

  public TutorProgressController(CoachingAccessService access) {
    this.access = access;
  }

  /** Read-only; the tutor is the authenticated user and never a request parameter. */
  @GetMapping("/{learnerId}/concepts")
  public List<Progress> concepts(JwtAuthenticationToken auth, @PathVariable UUID learnerId,
      @RequestParam(defaultValue = "20") int limit, @RequestParam(defaultValue = "0") int offset) {
    return access.progressForTutor(UserIdentity.userId(auth), learnerId, limit, offset);
  }
}
