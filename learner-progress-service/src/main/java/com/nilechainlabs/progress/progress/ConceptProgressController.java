package com.nilechainlabs.progress.progress;

import com.nilechainlabs.progress.security.UserIdentity;
import com.nilechainlabs.progress.service.CurrentLearner;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Roadmap §62: Concept Progress read surface. No write route — only the Kafka consumer writes. */
@RestController
@RequestMapping("/api/v1/progress/concepts")
public class ConceptProgressController {
  private final ConceptProgressService progress;
  private final CurrentLearner learners;

  public ConceptProgressController(ConceptProgressService progress, CurrentLearner learners) {
    this.progress = progress;
    this.learners = learners;
  }

  @GetMapping
  public List<ConceptProgressModels.Progress> list(JwtAuthenticationToken auth,
      @RequestParam(defaultValue = "20") int limit, @RequestParam(defaultValue = "0") int offset) {
    return progress.forLearner(learners.learnerFor(UserIdentity.userId(auth)), limit, offset);
  }

  @GetMapping("/{conceptId}")
  public ConceptProgressModels.Progress get(JwtAuthenticationToken auth,
      @PathVariable UUID conceptId) {
    return progress.get(learners.learnerFor(UserIdentity.userId(auth)), conceptId);
  }

  /** SR-PRG-009: one entry per actual status transition for this concept, most recent first. */
  @GetMapping("/{conceptId}/history")
  public List<ConceptProgressModels.HistoryEntry> history(JwtAuthenticationToken auth,
      @PathVariable UUID conceptId, @RequestParam(defaultValue = "20") int limit,
      @RequestParam(defaultValue = "0") int offset) {
    return progress.history(learners.learnerFor(UserIdentity.userId(auth)), conceptId, limit,
        offset);
  }
}
