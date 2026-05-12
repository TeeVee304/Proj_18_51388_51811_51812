package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Cabinet;

public record CabinetLockResultDTO(Cabinet cabinet, String remoteLock) {}
