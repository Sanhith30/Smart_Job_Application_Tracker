package com.sanhith.jobtracker.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * GlobalExceptionHandler — Centralized error handling for all REST controllers.
 *
 * <p>{@code @RestControllerAdvice} intercepts exceptions thrown anywhere in the
 * Controller → Service chain and converts them into clean JSON error responses.
 * Without this, Spring would return ugly HTML error pages or raw stack traces.
 *
 * <p>OOP Principle: <strong>Single Responsibility</strong> — exception handling
 * is extracted from controller methods into this dedicated class.
 *
 * <p>Best Practice: Never expose internal exception messages or stack traces
 * to the client in production. Log them server-side, return generic messages.
 *
 * @author Sanhith
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ==============================================================
    // Custom application exceptions
    // ==============================================================

    /**
     * Handles ResourceNotFoundException — thrown when a job/user is not found.
     * Returns 404 Not Found.
     */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleResourceNotFound(ResourceNotFoundException ex) {
        log.error("Resource not found: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    /**
     * Handles DuplicateResourceException — thrown during registration when
     * username or email already exists. Returns 409 Conflict.
     */
    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateResource(DuplicateResourceException ex) {
        log.error("Duplicate resource: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    // ==============================================================
    // Spring Security exceptions
    // ==============================================================

    /**
     * Handles invalid username/password during login.
     * Returns 401 Unauthorized.
     */
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ErrorResponse> handleBadCredentials(BadCredentialsException ex) {
        log.error("Authentication failed: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.UNAUTHORIZED, "Invalid username or password");
    }

    /**
     * Handles access to resources the user doesn't own.
     * Returns 403 Forbidden.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        log.error("Access denied: {}", ex.getMessage());
        return buildErrorResponse(HttpStatus.FORBIDDEN, "You do not have permission to access this resource");
    }

    // ==============================================================
    // Bean Validation exception (from @Valid)
    // ==============================================================

    /**
     * Handles @Valid failures on @RequestBody parameters.
     * Returns 400 Bad Request with field-level error details.
     *
     * <p>Example response when "company" is blank:
     * <pre>
     * {
     *   "status": 400,
     *   "message": "Validation failed",
     *   "errors": { "company": "Company name is required" }
     * }
     * </pre>
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName    = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            fieldErrors.put(fieldName, errorMessage);
        });

        log.warn("Validation failed for request: {}", fieldErrors);

        Map<String, Object> response = new HashMap<>();
        response.put("status",    HttpStatus.BAD_REQUEST.value());
        response.put("message",   "Validation failed");
        response.put("errors",    fieldErrors);
        response.put("timestamp", LocalDateTime.now().toString());

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    // ==============================================================
    // Catch-all — prevents internal error details leaking to client
    // ==============================================================

    /**
     * Fallback handler for any unhandled exception.
     * Returns 500 Internal Server Error with a generic message.
     * The real error is logged server-side for debugging.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
        log.error("Unexpected error occurred: {}", ex.getMessage(), ex);
        return buildErrorResponse(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "An unexpected error occurred. Please try again later."
        );
    }

    // ==============================================================
    // Helper method
    // ==============================================================

    private ResponseEntity<ErrorResponse> buildErrorResponse(HttpStatus status, String message) {
        ErrorResponse error = new ErrorResponse(
            status.value(),
            message,
            LocalDateTime.now().toString()
        );
        return ResponseEntity.status(status).body(error);
    }

    /**
     * Standardized error response body for all API errors.
     * Using a record (Java 16+) for a concise immutable data carrier.
     */
    public record ErrorResponse(int status, String message, String timestamp) {}
}
