package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Cabinet;

/**
 * DTO encapsulating the result of a cabinet lock operation.
 *
 * @param cabinet The cabinet that was locked
 * @param remoteLock Status or message associated with the remote lock action
 */
public record CabinetLockResultDTO(Cabinet cabinet, String remoteLock) {}
