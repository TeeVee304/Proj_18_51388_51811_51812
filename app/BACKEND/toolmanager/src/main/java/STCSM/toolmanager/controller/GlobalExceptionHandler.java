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
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", ex.getMessage()));
    }

    
    /**
     * Handles exceptions thrown due to illegal states or conflicts.
     *
     * @param ex the caught IllegalStateException
     * @return HTTP 409 response with error details
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleConflict(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", ex.getMessage()));
    }

    
    /**
     * Handles concurrency exceptions during domain operations.
     *
     * @param ex the caught concurrency-related runtime exception
     * @return HTTP 409 response with error details
     */
    @ExceptionHandler({
            ConcurrencyExhaustedException.class,
            AggregateConcurrencyException.class,
            DuplicateToolException.class
    })
    public ResponseEntity<Map<String, String>> handleConcurrencyConflict(RuntimeException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", ex.getMessage()));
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
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "An unexpected error occurred. Please try again later."));
    }
}
