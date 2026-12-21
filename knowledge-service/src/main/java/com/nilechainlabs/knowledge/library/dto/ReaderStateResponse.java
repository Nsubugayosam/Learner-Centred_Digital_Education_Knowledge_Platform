package com.nilechainlabs.knowledge.library.dto;

import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Builder
public record ReaderStateResponse(
        UUID resourceId,
        String position,
        BigDecimal percentageComplete,
        LocalDateTime lastOpenedAt) {
}
