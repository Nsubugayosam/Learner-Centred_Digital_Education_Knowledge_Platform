package com.nilechainlabs.knowledge.library.dto;

/** Allowed only while the resource is still DRAFT — see {@code ConceptUpdateRequest}'s rationale. */
public record ResourceUpdateRequest(String title, String description, String language,
    String accessClassification) {
}
