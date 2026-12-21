package com.nilechainlabs.knowledge.curriculum.dto;

/** Allowed only while the concept is still DRAFT (docs/platform/11-ai-rag-architecture.md §15
 *  Source Versioning rationale: a published concept's content does not silently change under a
 *  learner or an AI explanation already grounded in it). */
public record ConceptUpdateRequest(String name, String description) {
}
