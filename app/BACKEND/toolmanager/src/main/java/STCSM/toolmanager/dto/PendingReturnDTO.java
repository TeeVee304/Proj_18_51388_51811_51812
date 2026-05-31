package STCSM.toolmanager.dto;

/**
 * Data transfer object representing a tool pending return.
 */
public record PendingReturnDTO(String toolId, String description, String withdrawalDate) {}
