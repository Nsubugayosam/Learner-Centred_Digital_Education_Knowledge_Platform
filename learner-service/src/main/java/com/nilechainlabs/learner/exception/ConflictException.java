package com.nilechainlabs.learner.exception;

import org.springframework.http.HttpStatus;

/** The request conflicts with the resource's current state (e.g. a learner profile already
 *  exists for this user). */
public class ConflictException extends BusinessException {
    public ConflictException(String message) {
        super(message, HttpStatus.CONFLICT, "CONFLICT");
    }
}
