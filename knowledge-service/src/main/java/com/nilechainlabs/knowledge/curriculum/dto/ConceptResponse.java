package com.nilechainlabs.knowledge.curriculum.dto;

import lombok.Builder;

import java.util.UUID;

@Builder
public record ConceptResponse(
        UUID id,
        UUID subjectId,
        UUID parentConceptId,
        String name,
        String description,
        String status) {
}
