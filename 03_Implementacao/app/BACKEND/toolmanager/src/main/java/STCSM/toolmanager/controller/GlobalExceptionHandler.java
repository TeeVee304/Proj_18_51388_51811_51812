package STCSM.toolmanager.controller;

import STCSM.toolmanager.cqrs.aggregate.AggregateConcurrencyException;
import STCSM.toolmanager.cqrs.handler.ConcurrencyExhaustedException;
import STCSM.toolmanager.service.DuplicateToolException;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;


/**
 * Global exception handler providing centralized error handling across all controllers.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);


    /**
     * Handles exceptions thrown when an entity is not found.
     *
     * @param ex the caught EntityNotFoundException
     * @return HTTP 404 response with error details
     */
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(EntityNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
    }


    /**
     * Handles exceptions thrown due to illegal states or conflicts.
     *
     * @param ex the caught IllegalStateException
     * @return HTTP 409 response with error details
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleConflict(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }


    /**
     * Handles concurrency exceptions during domain operations.
     *
     * @param ex the caught concurrency-related runtime exception
     * @return HTTP 409 response with error details
     */
    @ExceptionHandler({ConcurrencyExhaustedException.class, AggregateConcurrencyException.class, DuplicateToolException.class})
    public ResponseEntity<Map<String, String>> handleConcurrencyConflict(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
    }


    /**
     * Handles illegal-argument errors (e.g. failed business validation) as 400.
     *
     * @param ex the caught IllegalArgumentException
     * @return HTTP 400 response with error details
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", ex.getMessage()));
    }


    /**
     * Handles authorization denials raised by Spring Security method security
     * (e.g. {@code @PreAuthorize}). Without this, the {@code Exception} fallback
     * below would turn a legitimate access-control denial into a misleading
     * HTTP 500 instead of the correct 403 Forbidden.
     *
     * @param ex the caught access-denied exception
     * @return HTTP 403 response
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Map<String, String>> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("error", "Access denied"));
    }


    /**
     * Handles bean-validation failures (a {@code @Valid} request body that
     * fails its constraints, e.g. {@code @NotBlank}/{@code @Min}).
     * Without this handler the exception falls through to {@link #handleGeneral},
     * which reports a misleading 500 instead of a 400 with the actual field errors.
     *
     * @param ex the caught MethodArgumentNotValidException
     * @return HTTP 400 response with a map of field name to error message
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return ResponseEntity.badRequest().body(errors);
    }


    /**
     * Handles database constraint violations (NOT NULL, unique, foreign key) that
     * are caused by malformed or conflicting client input. Without this, such input
     * would fall through to {@link #handleGeneral} and surface as a misleading 500.
     * The constraint details are logged server-side but not leaked to the client.
     *
     * @param ex the caught DataIntegrityViolationException
     * @return HTTP 409 response with a generic message
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, String>> handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Data integrity violation: {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", "The request could not be completed because it violates a data constraint."));
    }


    /**
     * Fallback handler for all unexpected exceptions.
     *
     * @param ex the caught Exception
     * @return HTTP 500 response with generic error details
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneral(Exception ex) {
        log.error("Unhandled exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("error", "An unexpected error occurred. Please try again later."));
    }
}
