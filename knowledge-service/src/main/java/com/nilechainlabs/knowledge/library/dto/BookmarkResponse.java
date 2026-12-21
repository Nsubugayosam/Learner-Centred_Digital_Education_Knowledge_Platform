package com.nilechainlabs.knowledge.library.dto;

import lombok.Builder;

import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record BookmarkResponse(
        UUID id,
        UUID resourceId,
        String position,
        String note,
        LocalDateTime createdAt) {
}
