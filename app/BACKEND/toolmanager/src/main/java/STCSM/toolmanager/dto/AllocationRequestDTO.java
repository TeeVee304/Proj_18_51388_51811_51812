package STCSM.toolmanager.dto;

/**
 * DTO carrying data for a tool allocation request.
 *
 * @param toolId Identifier of the tool to allocate
 * @param cabinetId Identifier of the destination cabinet
 */
public record AllocationRequestDTO(String toolId, String cabinetId) {}
