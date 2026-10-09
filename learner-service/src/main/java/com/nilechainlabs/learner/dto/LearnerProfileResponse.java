package com.nilechainlabs.learner.dto;

import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record LearnerProfileResponse(
        UUID id,
        UUID userId,
        String status,
        String educationLevelReference,
        String preferredLanguage,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
