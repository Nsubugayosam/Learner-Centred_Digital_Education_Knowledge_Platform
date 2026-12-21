package com.nilechainlabs.laboratory.web;

import com.nilechainlabs.laboratory.ai.ExperimentExplanations.Explanation;
import com.nilechainlabs.laboratory.attempt.AttemptService;
import com.nilechainlabs.laboratory.attempt.AttemptService.ActionRequest;
import com.nilechainlabs.laboratory.attempt.AttemptService.Attempt;
import com.nilechainlabs.laboratory.attempt.AttemptService.AttemptSummary;
import com.nilechainlabs.laboratory.attempt.AttemptService.CompleteRequest;
import com.nilechainlabs.laboratory.attempt.AttemptService.ExplainRequest;
import com.nilechainlabs.laboratory.attempt.AttemptService.MeasurementRequest;
import com.nilechainlabs.laboratory.attempt.AttemptService.NotebookRequest;
import com.nilechainlabs.laboratory.attempt.AttemptService.ObservationRequest;
import com.nilechainlabs.laboratory.experiment.ExperimentService;
import com.nilechainlabs.laboratory.experiment.ExperimentService.ReviewVersion;
import com.nilechainlabs.laboratory.experiment.ExperimentService.TransitionRequest;
import com.nilechainlabs.laboratory.experiment.ExperimentService.Version;
import com.nilechainlabs.laboratory.security.UserIdentity;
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

/** docs/virtual-laboratory/05 sections 49-51; learner routes and the governance routes. */
@RestController
@RequestMapping("/api/v1/laboratory")
public class LaboratoryController {
  private final ExperimentService experiments;
  private final AttemptService attempts;

  public LaboratoryController(ExperimentService experiments, AttemptService attempts) {
    this.experiments = experiments;
    this.attempts = attempts;
  }

  /** Published experiments, optionally filtered by subject, curriculum concept or search term. */
  @GetMapping("/experiments")
  public List<Version> published(@RequestParam(required = false) String subject,
      @RequestParam(required = false) UUID conceptId,
      @RequestParam(required = false) String q) {
    return experiments.published(subject, conceptId, q);
  }

  /** The caller's own learner attempts, newest first. */
  @GetMapping("/attempts")
  public List<AttemptSummary> history(JwtAuthenticationToken auth) {
    return attempts.history(UserIdentity.userId(auth));
  }

  /** One published experiment. */
  @GetMapping("/experiments/{experimentId}")
  public Version experiment(@PathVariable UUID experimentId) {
    return experiments.publishedExperiment(experimentId);
  }

  /** Starts or resumes the caller's attempt on a published experiment. */
  @PostMapping("/experiments/{experimentId}/attempts")
  @ResponseStatus(HttpStatus.CREATED)
  public Attempt start(JwtAuthenticationToken auth, @PathVariable UUID experimentId) {
    return attempts.startForLearner(UserIdentity.userId(auth), experimentId);
  }

  /** The caller's own attempt. */
  @GetMapping("/attempts/{attemptId}")
  public Attempt attempt(JwtAuthenticationToken auth, @PathVariable UUID attemptId) {
    return attempts.view(UserIdentity.userId(auth), attemptId);
  }

  /** Acts on the apparatus; the scientific model decides what happens. */
  @PostMapping("/attempts/{attemptId}/actions")
  public Attempt act(JwtAuthenticationToken auth, @PathVariable UUID attemptId,
      @RequestBody ActionRequest request) {
    return attempts.act(UserIdentity.userId(auth), attemptId, request);
  }

  /** Records a reading. */
  @PostMapping("/attempts/{attemptId}/measurements")
  public Attempt measure(JwtAuthenticationToken auth, @PathVariable UUID attemptId,
      @RequestBody MeasurementRequest request) {
    return attempts.measure(UserIdentity.userId(auth), attemptId, request);
  }

  /** Records what was observed. */
  @PostMapping("/attempts/{attemptId}/observations")
  public Attempt observe(JwtAuthenticationToken auth, @PathVariable UUID attemptId,
      @RequestBody ObservationRequest request) {
    return attempts.observe(UserIdentity.userId(auth), attemptId, request);
  }

  /** Saves calculations/analysis and reflection in the practical notebook. */
  @PostMapping("/attempts/{attemptId}/notebook")
  public Attempt notebook(JwtAuthenticationToken auth, @PathVariable UUID attemptId,
      @RequestBody NotebookRequest request) {
    return attempts.notebook(UserIdentity.userId(auth), attemptId, request);
  }

  /** Finishes the attempt with a conclusion. */
  @PostMapping("/attempts/{attemptId}/complete")
  public Attempt complete(JwtAuthenticationToken auth, @PathVariable UUID attemptId,
      @RequestBody CompleteRequest request) {
    return attempts.complete(UserIdentity.userId(auth), attemptId, request);
  }

  /** Asks the AI to explain what the scientific model produced; never changes the attempt. */
  @PostMapping("/attempts/{attemptId}/explain")
  public Explanation explain(JwtAuthenticationToken auth, @PathVariable UUID attemptId,
      @RequestBody ExplainRequest request) {
    return attempts.explain(UserIdentity.userId(auth), attemptId, request,
        auth.getToken().getTokenValue());
  }

  /** Every version and its decisions (LABORATORY:REVIEW). */
  @GetMapping("/governance/versions")
  public List<ReviewVersion> forReview() {
    return experiments.forReview();
  }

  /** Moves a version one governance step; publishing also needs LABORATORY:PUBLISH. */
  @PostMapping("/governance/versions/{versionId}/transitions")
  public ReviewVersion transition(JwtAuthenticationToken auth, @PathVariable UUID versionId,
      @RequestBody TransitionRequest request) {
    boolean mayPublish = auth.getAuthorities().stream()
        .anyMatch(authority -> "LABORATORY:PUBLISH".equals(authority.getAuthority()));
    return experiments.transition(UserIdentity.userId(auth), mayPublish, versionId, request);
  }

  /** Runs an unpublished version as a reviewer: no learner record, event or evidence. */
  @PostMapping("/governance/versions/{versionId}/attempts")
  @ResponseStatus(HttpStatus.CREATED)
  public Attempt review(JwtAuthenticationToken auth, @PathVariable UUID versionId) {
    return attempts.startForReview(UserIdentity.userId(auth), versionId);
  }
}
