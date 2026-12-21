package com.nilechainlabs.progress.evidence;

import com.nilechainlabs.progress.security.UserIdentity;
import com.nilechainlabs.progress.service.CurrentLearner;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Roadmap §63 transparency: a learner can see the evidence behind their own progress. */
@RestController
@RequestMapping("/api/v1/progress")
public class EvidenceController {
  private final LearningEvidenceService evidence;
  private final CurrentLearner learners;

  public EvidenceController(LearningEvidenceService evidence, CurrentLearner learners) {
    this.evidence = evidence;
    this.learners = learners;
  }

  @GetMapping("/evidence")
  public List<EvidenceModels.Evidence> evidence(JwtAuthenticationToken auth,
      @RequestParam(required = false) UUID conceptId,
      @RequestParam(defaultValue = "20") int limit, @RequestParam(defaultValue = "0") int offset) {
    UUID learner = learners.learnerFor(UserIdentity.userId(auth));
    return evidence.forLearner(learner, conceptId, limit, offset);
  }
}
