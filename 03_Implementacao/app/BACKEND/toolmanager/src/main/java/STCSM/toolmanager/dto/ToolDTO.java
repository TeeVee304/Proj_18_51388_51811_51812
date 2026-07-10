package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Tool;

import java.time.LocalDateTime;

/**
 * DTO for transferring tool state data.
 *
 * <p>Mirrors the shape every frontend consumer (and the
 * {@code /cabinets/{id}/tools} endpoint) already expects, so the API is
 * consistent regardless of which endpoint the tool data comes from.
 *
 * @param id Unique identifier of the tool
 * @param description Textual description of the tool
 * @param currentStatus Current physical tracking status
 * @param lastUpdated Timestamp of the last status update
 */
public record ToolDTO(
        String id,
        String description,
        Tool.ToolStatus currentStatus,
        LocalDateTime lastUpdated
) {
    /**
     * Maps a Tool entity to its corresponding DTO.
     *
     * @param t Source tool entity
     * @return Mapped tool DTO
     */
    public static ToolDTO from(Tool t) {
        if (t == null) return null;
        return new ToolDTO(t.getId(), t.getDescription(), t.getStatus(), t.getLastUpdated());
    }
}
