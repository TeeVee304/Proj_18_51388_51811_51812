package STCSM.toolmanager.cqrs.command;

import STCSM.toolmanager.dto.CabinetCloseEventDTO;

public record CabinetCloseCommand(
        String cabinetId,
        CabinetCloseEventDTO eventDTO
) {}
