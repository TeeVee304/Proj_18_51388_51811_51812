package STCSM.toolmanager.cqrs.command;

import STCSM.toolmanager.dto.CabinetCloseEventDTO;

/**
 * Command representing an intent to close a cabinet, potentially triggering tool reconciliation.
 *
 * @param cabinetId the identifier of the cabinet being closed
 * @param eventDTO  the data transfer object containing the closing details
 */
public record CabinetCloseCommand(
        String cabinetId,
        CabinetCloseEventDTO eventDTO
) {}
