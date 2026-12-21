package com.nilechainlabs.knowledge.library.dto;

import lombok.Builder;

import java.util.UUID;

@Builder
public record ResourceResponse(
        UUID id,
        String resourceType,
        String title,
        String description,
        String status,
        String language,
        String accessClassification) {
}
