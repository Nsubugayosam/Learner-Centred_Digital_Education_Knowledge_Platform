package com.nilechainlabs.progress.progress;

import com.nilechainlabs.progress.security.UserIdentity;
import com.nilechainlabs.progress.service.CurrentLearner;
import java.util.List;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Roadmap §65's "recommend next action" — the last step of Phase 4's first educational loop. */
@RestController
@RequestMapping("/api/v1/progress/recommendations")
public class RecommendationController {
  private final RecommendationService recommendations;
  private final CurrentLearner learners;

  public RecommendationController(RecommendationService recommendations, CurrentLearner learners) {
    this.recommendations = recommendations;
    this.learners = learners;
  }

  @GetMapping
  public List<RecommendationModels.Recommendation> list(JwtAuthenticationToken auth,
      @RequestParam(defaultValue = "20") int limit, @RequestParam(defaultValue = "0") int offset) {
    return recommendations.forLearner(learners.learnerFor(UserIdentity.userId(auth)), limit,
        offset);
  }
}
