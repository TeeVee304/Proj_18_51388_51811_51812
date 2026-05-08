package dto;

import model.Cabinet;

public record CabinetLockResultDTO(Cabinet cabinet, String remoteLock) {}
