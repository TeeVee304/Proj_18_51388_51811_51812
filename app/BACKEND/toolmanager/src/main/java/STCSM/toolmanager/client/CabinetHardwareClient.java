package stcsm.client;

public interface CabinetHardwareClient {
    String sendLockCommand(String ipAddress, String cabinetId);
}
