package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Allocation;

import java.time.LocalDateTime;

/**
 * DTO exposing a tool's current active allocation (UC07 - Consultar Alocacao de Ferramenta).
 * Only ever built from an active allocation (exitDate IS NULL); there is no DTO
 * representation for "no allocation" - the controller returns 404 in that case instead.
 */
public record AllocationDTO(
        String toolId,
        String cabinetId,
        LocalDateTime entryDate
) {
    public static AllocationDTO from(Allocation a) {
        if (a == null) return null;
        return new AllocationDTO(a.getId().getToolId(), a.getId().getCabinetId(), a.getId().getEntryDate());
    }
}
