package com.nilechainlabs.learner.controller;

import com.nilechainlabs.learner.dto.LearnerProfileRequest;
import com.nilechainlabs.learner.dto.LearnerProfileResponse;
import com.nilechainlabs.learner.service.LearnerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Self-service only in this first slice (see {@link com.nilechainlabs.learner.config.SecurityConfig}):
 * every endpoint acts on the calling user's own learner profile, resolved from the validated JWT's
 * {@code userId} claim — never from a client-supplied id, so one learner can never read or modify
 * another's profile by guessing/supplying a different id.
 */
@RestController
@RequestMapping("/api/v1/learners")
@RequiredArgsConstructor
public class LearnerController {

    private final LearnerService learnerService;

    @PostMapping("/me")
    public ResponseEntity<LearnerProfileResponse> createMine(JwtAuthenticationToken auth) {
        LearnerProfileResponse response = learnerService.createForUser(userIdOf(auth));
        return ResponseEntity.status(201).body(response);
    }

    @GetMapping("/me")
    public ResponseEntity<LearnerProfileResponse> getMine(JwtAuthenticationToken auth) {
        return ResponseEntity.ok(learnerService.getByUserId(userIdOf(auth)));
    }

    @PatchMapping("/me")
    public ResponseEntity<LearnerProfileResponse> updateMine(JwtAuthenticationToken auth,
                                                              @RequestBody LearnerProfileRequest request) {
        return ResponseEntity.ok(learnerService.updateByUserId(userIdOf(auth), request));
    }

    private UUID userIdOf(JwtAuthenticationToken auth) {
        Jwt jwt = auth.getToken();
        return UUID.fromString(jwt.getClaimAsString("userId"));
    }
}
