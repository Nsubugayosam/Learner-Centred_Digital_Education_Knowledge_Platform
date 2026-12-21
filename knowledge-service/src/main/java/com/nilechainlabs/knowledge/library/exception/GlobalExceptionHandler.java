package com.nilechainlabs.knowledge.library.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;

@Slf4j
@RestControllerAdvice(basePackages = "com.nilechainlabs.knowledge.library.controller",
    name = "libraryExceptionHandler")
public class GlobalExceptionHandler {

  /** Maps unreadable input without exposing parsing details or private request values. */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpServletRequest request) {
    // Parsing exception messages can contain private reading positions and bookmark notes.
    return build(HttpStatus.BAD_REQUEST, "A valid JSON request body is required.",
        "INVALID_REQUEST_BODY", request);
  }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException ex, HttpServletRequest request) {
        log.warn("Business rule violation ({}): {}", ex.getErrorCode(), ex.getMessage());
        return build(ex.getHttpStatus(), ex.getMessage(), ex.getErrorCode(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneralException(Exception ex, HttpServletRequest request) {
        log.error("Unhandled error: ", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.", "INTERNAL_ERROR", request);
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorResponse> handleInvalidParameter(Exception ex, HttpServletRequest request) {
        return build(HttpStatus.BAD_REQUEST, "A required request parameter is missing or invalid.",
                "INVALID_REQUEST_PARAMETER", request);
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, String errorCode,
                                                HttpServletRequest request) {
        ErrorResponse response = ErrorResponse.builder()
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .errorCode(errorCode)
                .correlationId(MDC.get("correlationId"))
                .timestamp(Instant.now())
                .path(request != null ? request.getRequestURI() : null)
                .build();
        return new ResponseEntity<>(response, status);
    }
}
