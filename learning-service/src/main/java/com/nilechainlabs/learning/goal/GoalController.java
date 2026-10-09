package com.nilechainlabs.learning.goal;

import static com.nilechainlabs.learning.security.UserIdentity.userId;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API design section 20: personal goal creation and listing only. */
@RestController
@RequestMapping("/api/v1/learning/goals")
public class GoalController {
  private final GoalService goals;

  public GoalController(GoalService goals) {
    this.goals = goals;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public LearningGoal create(JwtAuthenticationToken auth,
      @Valid @RequestBody CreateGoalRequest request) {
    return goals.create(userId(auth), request);
  }

  @GetMapping
  public List<LearningGoal> list(JwtAuthenticationToken auth,
      @RequestParam(defaultValue = "50") int limit, @RequestParam(defaultValue = "0") int offset) {
    return goals.list(userId(auth), limit, offset);
  }

}
