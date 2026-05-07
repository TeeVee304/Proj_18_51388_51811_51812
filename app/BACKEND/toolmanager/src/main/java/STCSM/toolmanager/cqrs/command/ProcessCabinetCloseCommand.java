package STCSM.toolmanager.cqrs.command;

import STCSM.toolmanager.dto.CabinetCloseEventDTO;

public record ProcessCabinetCloseCommand(
        String cabinetId,
        CabinetCloseEventDTO eventDTO
) {}
