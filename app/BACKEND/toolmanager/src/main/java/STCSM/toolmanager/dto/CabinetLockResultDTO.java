package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Cabinet;

/**
 * Data transfer object representing the result of locking a cabinet.
 */
public record CabinetLockResultDTO(Cabinet cabinet, String remoteLock) {}
