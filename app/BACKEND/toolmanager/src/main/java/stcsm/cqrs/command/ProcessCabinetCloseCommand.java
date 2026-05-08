package stcsm.cqrs.command;

import stcsm.dto.CabinetCloseEventDTO;

public record ProcessCabinetCloseCommand(
        String cabinetId,
        CabinetCloseEventDTO eventDTO
) {}
