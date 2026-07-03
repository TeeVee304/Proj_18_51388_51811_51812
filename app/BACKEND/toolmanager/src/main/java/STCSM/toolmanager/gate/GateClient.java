package STCSM.toolmanager.gate;

import STCSM.toolmanager.security.HmacService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class GateClient {

    private static final Logger log = LoggerFactory.getLogger(GateClient.class);

    private final String gateUrl;
    private final String hmacSecret;
    private final HmacService hmacService;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    public GateClient(@Value("${gate.url:http://localhost:5001}") String gateUrl,
                      @Value("${stcsm.security.gate-hmac-secret:${stcsm.security.hmac-secret}}") String hmacSecret,
                      @Value("${gate.connect-timeout-ms:2000}") int connectTimeoutMs,
                      @Value("${gate.read-timeout-ms:2000}") int readTimeoutMs,
                      HmacService hmacService,
                      ObjectMapper objectMapper) {
        this.gateUrl = gateUrl;
        this.hmacSecret = hmacSecret;
        this.hmacService = hmacService;
        this.objectMapper = objectMapper;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
        factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        this.restTemplate = new RestTemplate(factory);
    }

    public boolean pushTechnician(String technicianId, int pendingTools) {
        final String body;
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("technician_id", technicianId);
            payload.put("pending_tools", pendingTools);
            body = objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            log.error("Gate sync: failed to serialize payload for technician {}", technicianId, e);
            return false;
        }

        try {
            String timestamp = Long.toString(System.currentTimeMillis());
            String nonce = UUID.randomUUID().toString();
            String signature = hmacService.calculateHmac(timestamp + nonce + body, hmacSecret);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("X-STC-Signature", signature);
            headers.set("X-STC-Timestamp", timestamp);
            headers.set("X-STC-Nonce", nonce);

            ResponseEntity<String> response = restTemplate.postForEntity(
                    gateUrl + "/api/webhook/tools_updated", new HttpEntity<>(body, headers), String.class);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.debug("Gate sync OK: technician {} -> {} pending.", technicianId, pendingTools);
                return true;
            }
            log.warn("Gate sync: unexpected status {} for technician {}.", response.getStatusCode(), technicianId);
            return false;
        } catch (Exception e) {
            log.warn("Gate sync: could not reach gate at {} for technician {} — {}",
                    gateUrl, technicianId, e.getMessage());
            return false;
        }
    }
}
