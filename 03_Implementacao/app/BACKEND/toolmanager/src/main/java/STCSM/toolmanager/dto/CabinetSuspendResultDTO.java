package STCSM.toolmanager.dto;

import java.util.List;

/**
 * DTO encapsulating the result of a cabinet suspend/resume (bypass) operation.
 * See UC05: "Suspender Armário (Bypass)".
 *
 * @param cabinetId Identifier of the affected cabinet
 * @param suspended Whether the cabinet is now suspended (bypass mode)
 * @param pendencies Whether the cabinet had tools checked out (IN_USE) when suspended,
 *                   requiring manual reconciliation
 * @param pendingTools Tools that were IN_USE at the time of suspension, if any
 * @param message Human-readable summary of the outcome
 */
public record CabinetSuspendResultDTO(
        String cabinetId,
        boolean suspended,
        boolean pendencies,
        List<MissingToolDTO> pendingTools,
        String message
) {}
