package com.nilechainlabs.knowledge.curriculum.exception;

import org.springframework.http.HttpStatus;

/** The requested state transition is not valid from the entity's current state. */
public class ConflictException extends BusinessException {
    public ConflictException(String message) {
        super(message, HttpStatus.CONFLICT, "CONFLICT");
    }
}
