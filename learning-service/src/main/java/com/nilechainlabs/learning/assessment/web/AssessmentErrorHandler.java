package com.nilechainlabs.learning.assessment.web;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Errors never echo private assessment data or invalid values. */
@RestControllerAdvice(basePackages = "com.nilechainlabs.learning.assessment")
@org.springframework.core.annotation.Order(0)
public class AssessmentErrorHandler {
  /** Report a predefined error and safe status. */
  @ExceptionHandler(AssessmentRequestException.class)
  public ResponseEntity<Map<String, String>> business(AssessmentRequestException exception) {
    var response = ResponseEntity.status(exception.status());
    return response.body(Map.of("code", exception.code(), "message", exception.getMessage()));
  }

  @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
      MethodArgumentTypeMismatchException.class})
  public ResponseEntity<Map<String, String>> invalid(Exception exception) {
    return ResponseEntity.badRequest().body(Map.of(
        "code", "INVALID_REQUEST", "message", "Invalid assessment request"));
  }

  @ExceptionHandler(com.nilechainlabs.learning.web.LearningRequestException.class)
  public ResponseEntity<Map<String, String>> identity(
      com.nilechainlabs.learning.web.LearningRequestException exception) {
    return ResponseEntity.status(exception.status()).body(Map.of(
        "code", exception.code(), "message", exception.getMessage()));
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, String>> unexpected(Exception exception) {
    return ResponseEntity.internalServerError().body(Map.of(
        "code", "INTERNAL_ERROR", "message", "Unable to process assessment request"));
  }
}
