package cqrs.command;

import dto.CabinetCloseEventDTO;

public record ProcessCabinetCloseCommand(
        String cabinetId,
        CabinetCloseEventDTO eventDTO
) {}
