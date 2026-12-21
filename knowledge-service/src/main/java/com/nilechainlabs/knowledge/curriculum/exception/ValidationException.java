package com.nilechainlabs.knowledge.curriculum.exception;

import org.springframework.http.HttpStatus;

/** The caller supplied invalid or insufficient input for this operation. */
public class ValidationException extends BusinessException {
    public ValidationException(String message) {
        super(message, HttpStatus.BAD_REQUEST, "VALIDATION_FAILED");
    }
}
