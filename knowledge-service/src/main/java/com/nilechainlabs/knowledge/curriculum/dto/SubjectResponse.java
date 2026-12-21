package com.nilechainlabs.knowledge.curriculum.dto;

import lombok.Builder;

import java.util.UUID;

@Builder
public record SubjectResponse(UUID id, String name, String code, String status) {
}
