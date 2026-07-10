package STCSM.toolmanager.dto;

/**
 * DTO representing a tool that is currently borrowed and pending return.
 *
 * @param toolId Identifier of the borrowed tool
 * @param description Description of the tool
 * @param withdrawalDate Date and time when the tool was withdrawn
 */
public record PendingReturnDTO(String toolId, String description, String withdrawalDate) {}
