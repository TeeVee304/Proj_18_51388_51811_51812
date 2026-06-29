package STCSM.toolmanager.service;

/**
 * Exception thrown when attempting to create or register a tool that already exists.
 */
public class DuplicateToolException extends RuntimeException {

    public DuplicateToolException(String toolId) {
        super("Tool already exists: " + toolId);
    }
}
