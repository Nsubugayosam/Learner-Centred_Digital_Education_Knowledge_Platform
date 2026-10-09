package com.nilechainlabs.learner.controller;

import com.nilechainlabs.learner.service.LearnerPreferencesService;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Self-service preferences; caller identity always comes from the validated token. */
@RestController
@RequestMapping("/api/v1/learners/me/preferences")
public class LearnerPreferencesController {
  private final LearnerPreferencesService preferences;

  public LearnerPreferencesController(LearnerPreferencesService preferences) {
    this.preferences = preferences;
  }

  @GetMapping
  public Map<String, String> get(JwtAuthenticationToken auth) {
    return preferences.get(UUID.fromString(auth.getToken().getClaimAsString("userId")));
  }

  @PutMapping
  public Map<String, String> update(JwtAuthenticationToken auth,
      @RequestBody Map<String, String> values) {
    return preferences.update(UUID.fromString(auth.getToken().getClaimAsString("userId")), values);
  }
}
