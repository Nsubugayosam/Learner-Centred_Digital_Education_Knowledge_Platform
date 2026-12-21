package com.nilechainlabs.knowledge.curriculum.exception;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class ErrorResponse {
    private final int status;
    private final String error;
    private final String message;
    private final String errorCode;
    private final String correlationId;
    private final Instant timestamp;
    private final String path;
}
