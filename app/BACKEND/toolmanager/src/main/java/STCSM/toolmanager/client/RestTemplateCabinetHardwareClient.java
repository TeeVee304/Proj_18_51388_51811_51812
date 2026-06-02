package STCSM.toolmanager.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

/**
 * Implementation of CabinetHardwareClient using RestTemplate.
 */
@Component
public class RestTemplateCabinetHardwareClient implements CabinetHardwareClient {

    private static final Logger log = LoggerFactory.getLogger(RestTemplateCabinetHardwareClient.class);
    private final RestTemplate restTemplate;

    public RestTemplateCabinetHardwareClient() {
        this.restTemplate = new RestTemplate();
    }

    /**
     * Sends a lock command to the cabinet hardware.
     * @param ipAddress The IP address of the hardware.
     * @param cabinetId The ID of the cabinet.
     * @return The result of the lock command.
     */
    @Override
    public String sendLockCommand(String ipAddress, String cabinetId) {
        if (ipAddress == null || ipAddress.isBlank()) {
            return "no_ip_configured";
        }

        String lockUrl = "http://" + ipAddress + ":5000/lock";
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String body = "{\"cabinetId\":\"" + cabinetId + "\"}";
            HttpEntity<String> entity = new HttpEntity<>(body, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    lockUrl, HttpMethod.PUT, entity, String.class
            );
            log.info("Remote lock sent to {} → {}", lockUrl, response.getStatusCode());
            return "ok:" + response.getStatusCode();

        } catch (Exception e) {
            log.warn("Could not reach cabinet {} at {} — {}", cabinetId, lockUrl, e.getMessage());
            return "unreachable:" + e.getMessage();
        }
    }

    /**
     * Sends an unlock command to the cabinet hardware.
     * @param ipAddress The IP address of the hardware.
     * @param cabinetId The ID of the cabinet.
     * @return The result of the unlock command.
     */
    @Override
    public String sendUnlockCommand(String ipAddress, String cabinetId) {
        if (ipAddress == null || ipAddress.isBlank()) {
            return "no_ip_configured";
        }

        String unlockUrl = "http://" + ipAddress + ":5000/unlock";
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String body = "{\"cabinetId\":\"" + cabinetId + "\"}";
            HttpEntity<String> entity = new HttpEntity<>(body, headers);

            ResponseEntity<String> response = restTemplate.exchange(
                    unlockUrl, HttpMethod.PUT, entity, String.class
            );
            log.info("Remote unlock sent to {} → {}", unlockUrl, response.getStatusCode());
            return "ok:" + response.getStatusCode();

        } catch (Exception e) {
            log.warn("Could not reach cabinet {} at {} — {}", cabinetId, unlockUrl, e.getMessage());
            return "unreachable:" + e.getMessage();
        }
    }
}
