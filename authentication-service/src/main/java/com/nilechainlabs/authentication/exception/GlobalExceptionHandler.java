package com.nilechainlabs.authentication.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Preserves the Authentication error envelope while keeping invalid request values private. */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

  /** Returns only server-defined field names and constraint codes for invalid request fields. */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleValidation(
      MethodArgumentNotValidException ex, HttpServletRequest request) {
    // Constraint messages and exception text can contain submitted secrets. Only return metadata.
    var fieldErrors = ex.getBindingResult().getFieldErrors().stream()
        .map(error -> Map.of("field", error.getField(),
            "code", error.getCode() != null ? error.getCode() : "Invalid"))
        .toList();
    return build(HttpStatus.BAD_REQUEST, "Request validation failed.", "VALIDATION_FAILED",
        request, Map.of("fieldErrors", fieldErrors));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpServletRequest request) {
    return build(HttpStatus.BAD_REQUEST, "A valid JSON request body is required.",
        "INVALID_REQUEST_BODY", request);
  }

  @ExceptionHandler(BusinessException.class)
  public ResponseEntity<ErrorResponse> handleBusinessException(
      BusinessException ex, HttpServletRequest request) {
    log.warn("Business rule violation ({}): {}", ex.getErrorCode(), ex.getMessage());
    return build(ex.getHttpStatus(), ex.getMessage(), ex.getErrorCode(), request);
  }

  @ExceptionHandler(AccountNotActiveException.class)
  public ResponseEntity<ErrorResponse> handleAccountNotActive(
      AccountNotActiveException ex, HttpServletRequest request) {
    return build(ex.getHttpStatus(), ex.getMessage(), ex.getErrorCode(), request,
        Map.of("accountStatus", ex.getAccountStatus() == null ? "UNKNOWN" : ex.getAccountStatus()));
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<ErrorResponse> handleIllegalArgument(
      IllegalArgumentException ex, HttpServletRequest request) {
    return build(HttpStatus.BAD_REQUEST, ex.getMessage(), "INVALID_ARGUMENT", request);
  }

  /** Method-security denials must remain denials even when raised inside a controller call. */
  @ExceptionHandler(AccessDeniedException.class)
  public ResponseEntity<ErrorResponse> handleAccessDenied(HttpServletRequest request) {
    return build(HttpStatus.FORBIDDEN, "Access denied.", "ACCESS_DENIED", request);
  }

  /** Retains the existing fallback for unexpected server failures. */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGeneralException(
      Exception ex, HttpServletRequest request) {
    log.error("Unhandled error: ", ex);
    return build(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.",
        "INTERNAL_ERROR", request);
  }

  private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, String errorCode,
      HttpServletRequest request) {
    return build(status, message, errorCode, request, null);
  }

  private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, String errorCode,
      HttpServletRequest request, Map<String, Object> details) {
    ErrorResponse response = ErrorResponse.builder()
        .status(status.value())
        .error(status.getReasonPhrase())
        .message(message)
        .errorCode(errorCode)
        .correlationId(MDC.get("correlationId"))
        .timestamp(Instant.now())
        .path(request != null ? request.getRequestURI() : null)
        .details(details)
        .build();
    return new ResponseEntity<>(response, status);
  }
}
