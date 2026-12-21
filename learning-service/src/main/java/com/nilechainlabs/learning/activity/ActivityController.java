package com.nilechainlabs.learning.activity;

import static com.nilechainlabs.learning.security.UserIdentity.userId;

import com.nilechainlabs.learning.web.LearningRequestException;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API design section 19: independent owner-scoped activity commands and queries. */
@RestController
@RequestMapping("/api/v1/learning/activities")
public class ActivityController {
  private static final String ASSIGN = "LEARNING:ASSIGN";
  private final ActivityService activities;

  public ActivityController(ActivityService activities) {
    this.activities = activities;
  }

  /** A learner's own activity, or learning an educator assigns within one context. */
  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public LearningActivity create(JwtAuthenticationToken auth,
      @Valid @RequestBody CreateActivityRequest request) {
    if (!request.assignment()) {
      return activities.create(userId(auth), request);
    }
    // Security doc 14: permission AND relationship; the relationship is checked in the service.
    if (auth.getAuthorities().stream().noneMatch(a -> ASSIGN.equals(a.getAuthority()))) {
      throw new LearningRequestException(403, "FORBIDDEN", "Not allowed to assign learning");
    }
    return activities.assign(userId(auth), request);
  }

  /** Learning this educator assigned, limited to learners still in their scope. */
  @GetMapping("/assigned")
  public List<LearningActivity> assigned(JwtAuthenticationToken auth,
      @RequestParam(defaultValue = "50") int limit, @RequestParam(defaultValue = "0") int offset) {
    return activities.assignedBy(userId(auth), limit, offset);
  }

  @GetMapping
  public List<LearningActivity> list(JwtAuthenticationToken auth,
      @RequestParam(defaultValue = "50") int limit, @RequestParam(defaultValue = "0") int offset) {
    return activities.list(userId(auth), limit, offset);
  }

  @GetMapping("/{activityId}")
  public LearningActivity get(JwtAuthenticationToken auth, @PathVariable UUID activityId) {
    return activities.get(userId(auth), activityId);
  }

  @PatchMapping("/{activityId}")
  public LearningActivity transition(JwtAuthenticationToken auth, @PathVariable UUID activityId,
      @Valid @RequestBody ActivityStatusRequest request) {
    return activities.transition(userId(auth), activityId, request.status());
  }
}
