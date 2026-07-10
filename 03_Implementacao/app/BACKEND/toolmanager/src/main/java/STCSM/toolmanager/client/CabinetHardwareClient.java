package STCSM.toolmanager.client;

/**
 * Client interface for interacting with cabinet hardware to execute lock and unlock commands.
 * Handles external communication with the physical cabinet devices.
 */
public interface CabinetHardwareClient {
    
    /**
     * Sends a lock command to the specified cabinet hardware.
     *
     * @param ipAddress the IP address of the cabinet hardware
     * @param cabinetId the identifier of the cabinet
     * @return a status string representing the outcome of the lock command
     */
    String sendLockCommand(String ipAddress, String cabinetId);

    /**
     * Sends an unlock command to the specified cabinet hardware.
     *
     * @param ipAddress the IP address of the cabinet hardware
     * @param cabinetId the identifier of the cabinet
     * @return a status string representing the outcome of the unlock command
     */
    String sendUnlockCommand(String ipAddress, String cabinetId);
}
