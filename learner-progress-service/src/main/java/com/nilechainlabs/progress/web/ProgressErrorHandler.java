package com.nilechainlabs.progress.web;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Errors never echo private evidence data or invalid values. */
@RestControllerAdvice
public class ProgressErrorHandler {
  /** Report a predefined error and bounded retry advice for projection lag. */
  @ExceptionHandler(ProgressRequestException.class)
  public ResponseEntity<Map<String, String>> business(ProgressRequestException exception) {
    var response = ResponseEntity.status(exception.status());
    if ("LEARNER_NOT_PROJECTED".equals(exception.code())) {
      response.header("Retry-After", "2");
    }
    return response.body(Map.of("code", exception.code(), "message", exception.getMessage()));
  }

  @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
      MethodArgumentTypeMismatchException.class})
  public ResponseEntity<Map<String, String>> invalid(Exception exception) {
    return ResponseEntity.badRequest().body(Map.of(
        "code", "INVALID_REQUEST", "message", "Invalid progress request"));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, String>> unexpected(Exception exception) {
    return ResponseEntity.internalServerError().body(Map.of(
        "code", "INTERNAL_ERROR", "message", "Unable to process progress request"));
  }
}
