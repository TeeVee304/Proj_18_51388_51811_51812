package STCSM.toolmanager.service;

/**
 * Raised when creating a tool whose id already has an event stream — a genuine
 * duplicate (not a transient race), so it is surfaced as HTTP 409 rather than
 * retried.
 */
public class DuplicateToolException extends RuntimeException {

    public DuplicateToolException(String toolId) {
        super("Tool already exists: " + toolId);
    }
}
