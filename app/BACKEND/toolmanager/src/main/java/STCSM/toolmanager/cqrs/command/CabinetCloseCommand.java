package STCSM.toolmanager.cqrs.command;

import STCSM.toolmanager.dto.CabinetCloseEventDTO;

/**
 * Command representing the action of closing a cabinet.
 */
public record CabinetCloseCommand(
        String cabinetId,
        CabinetCloseEventDTO eventDTO
) {}
