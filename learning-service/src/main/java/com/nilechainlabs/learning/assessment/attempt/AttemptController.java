package com.nilechainlabs.learning.assessment.attempt;

import com.nilechainlabs.learning.security.UserIdentity;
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

/** OPEN attempt-access policy: any authenticated learner, no organisation/educator relationship. */
@RestController
@RequestMapping("/api/v1/assessments")
public class AttemptController {
  private final AttemptService attempts;

  public AttemptController(AttemptService attempts) {
    this.attempts = attempts;
  }

  @GetMapping("/published")
  public List<AttemptModels.OpenAssessment> openAssessments(JwtAuthenticationToken auth,
      @RequestParam(defaultValue = "20") int limit, @RequestParam(defaultValue = "0") int offset) {
    return attempts.openAssessments(UserIdentity.userId(auth), limit, offset);
  }

  @PostMapping("/{assessmentId}/attempts")
  @ResponseStatus(HttpStatus.CREATED)
  public AttemptModels.Detail start(JwtAuthenticationToken auth, @PathVariable UUID assessmentId) {
    return attempts.start(UserIdentity.userId(auth), assessmentId);
  }

  @GetMapping("/attempts")
  public List<AttemptModels.Attempt> history(JwtAuthenticationToken auth,
      @RequestParam(defaultValue = "20") int limit, @RequestParam(defaultValue = "0") int offset) {
    return attempts.history(UserIdentity.userId(auth), limit, offset);
  }

  @GetMapping("/attempts/{attemptId}")
  public AttemptModels.Detail get(JwtAuthenticationToken auth, @PathVariable UUID attemptId) {
    return attempts.get(UserIdentity.userId(auth), attemptId);
  }

  @PostMapping("/attempts/{attemptId}/responses")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void answer(JwtAuthenticationToken auth, @PathVariable UUID attemptId,
      @Valid @RequestBody AttemptModels.AnswerRequest request) {
    attempts.answer(UserIdentity.userId(auth), attemptId, request);
  }

  @PostMapping("/attempts/{attemptId}/submit")
  public AttemptModels.Detail submit(JwtAuthenticationToken auth, @PathVariable UUID attemptId) {
    return attempts.submit(UserIdentity.userId(auth), attemptId);
  }
}
