package com.nilechainlabs.knowledge.curriculum.dto;

import java.util.UUID;

/** Created as DRAFT; {@code parentConceptId} is optional (omit for a top-level concept). */
public record ConceptCreateRequest(UUID subjectId, UUID parentConceptId, String name,
    String description) {
}
