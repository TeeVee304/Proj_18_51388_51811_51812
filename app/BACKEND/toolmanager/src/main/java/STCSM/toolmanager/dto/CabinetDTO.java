package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.Cabinet.NetworkStatus;
import java.time.LocalDateTime;

/**
 * DTO for transferring cabinet state data.
 *
 * @param id Unique identifier of the cabinet
 * @param location Physical location of the cabinet
 * @param macAddress MAC address for network identity
 * @param capacity Maximum tool capacity
 * @param networkStatus Current network connection status
 * @param ipAddress Current IP address
 * @param lastHeartbeat Timestamp of the most recent heartbeat
 * @param isLocked Indicates whether the cabinet is currently locked
 * @param suspended Indicates whether the cabinet is currently in bypass/suspension (UC05)
 * @param suspendedAt Timestamp of when the cabinet was suspended, if applicable
 */
public record CabinetDTO(
    String id,
    String location,
    String macAddress,
    Integer capacity,
    NetworkStatus networkStatus,
    String ipAddress,
    LocalDateTime lastHeartbeat,
    boolean isLocked,
    boolean suspended,
    LocalDateTime suspendedAt
) {
    /**
     * Maps a Cabinet entity to its corresponding DTO.
     *
     * @param c Source cabinet entity
     * @return Mapped cabinet DTO
     */
    public static CabinetDTO from(Cabinet c) {
        if (c == null) return null;
        return new CabinetDTO(
            c.getId(),
            c.getLocation(),
            c.getMacAddress(),
            c.getCapacity(),
            c.getNetworkStatus(),
            c.getIpAddress(),
            c.getLastHeartbeat(),
            c.isLocked(),
            c.isSuspended(),
            c.getSuspendedAt()
        );
    }
}
