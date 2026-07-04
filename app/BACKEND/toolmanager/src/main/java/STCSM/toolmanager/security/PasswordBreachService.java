package STCSM.toolmanager.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;

/**
 * Checks candidate passwords against the Have I Been Pwned (HIBP) breach corpus
 * using the k-anonymity range API — the full password (and even its full hash)
 * never leaves the server: only the first 5 hex chars of the SHA-1 are sent, and
 * the matching suffix is compared locally.
 *
 * <p>Implements NIST SP&nbsp;800-63B §5.1.1.2, which requires rejecting passwords
 * "obtained from previous breach corpuses". The check <b>fails open</b>: if the
 * service is disabled, unreachable, or times out, password creation is allowed
 * (offline development must not be blocked), and only the length/complexity policy
 * applies. Enable strict behaviour per environment via configuration.
 */
@Service
public class PasswordBreachService {

    private static final Logger log = LoggerFactory.getLogger(PasswordBreachService.class);
    private static final String RANGE_API = "https://api.pwnedpasswords.com/range/";

    private final boolean enabled;
    private final HttpClient httpClient;

    public PasswordBreachService(
            @Value("${stcsm.security.pwned-check-enabled:true}") boolean enabled,
            @Value("${stcsm.security.pwned-check-timeout-ms:2500}") int timeoutMs) {
        this.enabled = enabled;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMs))
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }

    /**
     * Returns true if the password is known to appear in a public breach.
     * Never throws: on any error it returns false (fail-open).
     *
     * @param password the plaintext candidate password
     * @return true if the password was found in the breach corpus
     */
    public boolean isBreached(String password) {
        if (!enabled || password == null || password.isEmpty()) {
            return false;
        }
        try {
            String sha1 = sha1Hex(password);
            String prefix = sha1.substring(0, 5);
            String suffix = sha1.substring(5);

            HttpRequest request = HttpRequest.newBuilder(URI.create(RANGE_API + prefix))
                    .timeout(Duration.ofSeconds(3))
                    .header("Add-Padding", "true")
                    .header("User-Agent", "STCSM-ToolManager")
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return false;
            }
            for (String line : response.body().split("\\r?\\n")) {
                int sep = line.indexOf(':');
                String candidate = sep >= 0 ? line.substring(0, sep) : line;
                if (candidate.equalsIgnoreCase(suffix)) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            log.warn("Password breach check unavailable ({}); allowing by fail-open policy.", e.getMessage());
            return false;
        }
    }

    private static String sha1Hex(String value) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        byte[] digest = md.digest(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            hex.append(Character.forDigit((b >> 4) & 0xF, 16));
            hex.append(Character.forDigit(b & 0xF, 16));
        }
        return hex.toString().toUpperCase();
    }
}
