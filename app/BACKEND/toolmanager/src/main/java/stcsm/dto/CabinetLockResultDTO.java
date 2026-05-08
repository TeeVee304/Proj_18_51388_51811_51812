package stcsm.dto;

import stcsm.model.Cabinet;

public record CabinetLockResultDTO(Cabinet cabinet, String remoteLock) {}
