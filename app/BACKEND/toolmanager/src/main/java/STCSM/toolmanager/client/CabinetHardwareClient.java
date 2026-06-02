package STCSM.toolmanager.client;

/**
 * Client interface for interacting with cabinet hardware.
 */
public interface CabinetHardwareClient {
    /**
     * Sends a lock command to the cabinet hardware.
     * @param ipAddress The IP address of the hardware.
     * @param cabinetId The ID of the cabinet.
     * @return The result of the command.
     */
    String sendLockCommand(String ipAddress, String cabinetId);

    /**
     * Sends an unlock command to the cabinet hardware.
     * @param ipAddress The IP address of the hardware.
     * @param cabinetId The ID of the cabinet.
     * @return The result of the command.
     */
    String sendUnlockCommand(String ipAddress, String cabinetId);
}
