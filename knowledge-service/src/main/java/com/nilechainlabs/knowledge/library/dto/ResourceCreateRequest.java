package com.nilechainlabs.knowledge.library.dto;

import java.util.UUID;

/** Created as DRAFT; {@code conceptId} is optional — when supplied, a Curriculum mapping row is
 *  created alongside the resource so it can later be discovered by concept once published. */
public record ResourceCreateRequest(String resourceType, String title, String description,
    String language, String accessClassification, UUID conceptId) {
}
