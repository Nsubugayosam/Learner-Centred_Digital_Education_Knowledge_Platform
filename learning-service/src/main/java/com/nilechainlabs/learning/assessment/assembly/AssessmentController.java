package com.nilechainlabs.learning.assessment.assembly;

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

/** Reuses ASSESSMENT:CREATE: assembling and publishing owned questions is part of authoring. */
@RestController
@RequestMapping("/api/v1/assessments")
public class AssessmentController {
  private final AssessmentService assessments;

  public AssessmentController(AssessmentService assessments) {
    this.assessments = assessments;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public AssessmentModels.Assessment create(JwtAuthenticationToken auth,
      @Valid @RequestBody AssessmentModels.Create request) {
    return assessments.create(UserIdentity.userId(auth), request);
  }

  @GetMapping
  public List<AssessmentModels.Assessment> list(JwtAuthenticationToken auth,
      @RequestParam(defaultValue = "20") int limit, @RequestParam(defaultValue = "0") int offset) {
    return assessments.list(UserIdentity.userId(auth), limit, offset);
  }

  @GetMapping("/{assessmentId}")
  public AssessmentModels.Assessment get(JwtAuthenticationToken auth,
      @PathVariable UUID assessmentId) {
    return assessments.get(UserIdentity.userId(auth), assessmentId);
  }

  @PostMapping("/{assessmentId}/items")
  @ResponseStatus(HttpStatus.CREATED)
  public void addItem(JwtAuthenticationToken auth, @PathVariable UUID assessmentId,
      @Valid @RequestBody AssessmentModels.AddItem request) {
    assessments.addItem(UserIdentity.userId(auth), assessmentId, request);
  }

  @GetMapping("/{assessmentId}/items")
  public List<AssessmentModels.Item> listItems(JwtAuthenticationToken auth,
      @PathVariable UUID assessmentId) {
    return assessments.listItems(UserIdentity.userId(auth), assessmentId);
  }

  @PostMapping("/{assessmentId}/publish")
  public AssessmentModels.Assessment publish(JwtAuthenticationToken auth,
      @PathVariable UUID assessmentId) {
    return assessments.publish(UserIdentity.userId(auth), assessmentId);
  }
}
