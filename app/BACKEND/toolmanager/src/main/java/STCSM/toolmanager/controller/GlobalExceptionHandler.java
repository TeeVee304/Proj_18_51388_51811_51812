package STCSM.toolmanager.controller;

import STCSM.toolmanager.cqrs.aggregate.AggregateConcurrencyException;
import STCSM.toolmanager.cqrs.handler.ConcurrencyExhaustedException;
import STCSM.toolmanager.service.DuplicateToolException;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Centralised exception → HTTP status mapping.
 *
 * Controllers should let exceptions propagate; this handler converts them
 * to structured JSON responses so callers always get a consistent error body.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 404 — resource not found. */
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(EntityNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", ex.getMessage()));
    }

    /** 409 — business-rule conflict (e.g. duplicate username). */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleConflict(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", ex.getMessage()));
    }

    /** 409 — optimistic-concurrency conflict (duplicate id or exhausted retries). */
    @ExceptionHandler({
            ConcurrencyExhaustedException.class,
            AggregateConcurrencyException.class,
            DuplicateToolException.class
    })
    public ResponseEntity<Map<String, String>> handleConcurrencyConflict(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", ex.getMessage()));
    }

    /** 500 — anything else we did not anticipate. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneral(Exception ex) {
        log.error("Unhandled exception", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "An unexpected error occurred. Please try again later."));
    }
}
