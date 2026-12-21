package com.nilechainlabs.analytics.analytics;

import com.nilechainlabs.analytics.analytics.AnalyticsService.AssessmentMetric;
import com.nilechainlabs.analytics.analytics.AnalyticsService.LearnerSummary;
import com.nilechainlabs.analytics.analytics.AnalyticsService.OrganisationSummary;
import com.nilechainlabs.analytics.analytics.AnalyticsService.ResourceMetric;
import com.nilechainlabs.analytics.security.UserIdentity;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** docs/platform/08 section 25: read-only derived views. */
@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {
  private final AnalyticsService service;

  public AnalyticsController(AnalyticsService service) {
    this.service = service;
  }

  /** The caller's own last 30 days. */
  @GetMapping("/learners/{learnerId}")
  public LearnerSummary learner(JwtAuthenticationToken auth, @PathVariable UUID learnerId) {
    return service.learner(UserIdentity.userId(auth), learnerId);
  }

  /** Aggregates for an organisation's admins. */
  @GetMapping("/organisations/{organisationId}")
  public OrganisationSummary organisation(JwtAuthenticationToken auth,
      @PathVariable UUID organisationId) {
    return service.organisation(UserIdentity.userId(auth), organisationId);
  }

  /** Platform assessment aggregates (ANALYTICS:VIEW). */
  @GetMapping("/assessments")
  public List<AssessmentMetric> assessments() {
    return service.assessments();
  }

  /** Platform resource aggregates (ANALYTICS:VIEW). */
  @GetMapping("/resources")
  public List<ResourceMetric> resources() {
    return service.resources();
  }
}
