package STCSM.toolmanager.dto;

/**
 * DTO representing a tool that is reported missing.
 *
 * @param toolId Identifier of the missing tool
 * @param description Description of the tool
 * @param status Last known status of the tool
 */
public record MissingToolDTO(String toolId, String description, String status) {}
