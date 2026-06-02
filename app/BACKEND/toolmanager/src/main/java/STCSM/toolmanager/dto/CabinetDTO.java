package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.Cabinet.NetworkStatus;
import java.time.LocalDateTime;

/**
 * Data transfer object representing a tool cabinet.
 */
public record CabinetDTO(
    String id,
    String location,
    String macAddress,
    Integer capacity,
    NetworkStatus networkStatus,
    String ipAddress,
    LocalDateTime lastHeartbeat,
    boolean isLocked
) {
    /**
     * Converts a Cabinet model to a CabinetDTO.
     *
     * @param c The Cabinet model to convert.
     * @return The resulting CabinetDTO.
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
            c.isLocked()
        );
    }
}
