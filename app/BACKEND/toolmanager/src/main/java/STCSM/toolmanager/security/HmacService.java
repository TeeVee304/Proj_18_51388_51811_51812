package STCSM.toolmanager.security;

import org.springframework.stereotype.Service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;


/**
 * Service providing capabilities to calculate and verify HMAC signatures.
 */
@Service
public class HmacService {

    private static final String ALGORITHM = "HmacSHA256";

    
    /**
     * Calculates the HMAC signature for the provided data and secret.
     *
     * @param data the data to sign
     * @param secret the secret key
     * @return the Base64-encoded HMAC signature
     */
    public String calculateHmac(String data, String secret) {
        try {
            SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM);
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(secretKeySpec);
            byte[] hmacBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            System.out.println("hmac:" + data);
            return Base64.getEncoder().encodeToString(hmacBytes);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new RuntimeException("Failed to calculate HMAC", e);
        }
    }

    
    /**
     * Verifies whether the provided signature matches the calculated HMAC for the data.
     *
     * @param data the original data
     * @param secret the secret key
     * @param providedSignature the signature to verify against
     * @return true if the signature is valid, false otherwise
     */
    public boolean verifyHmac(String data, String secret, String providedSignature) {
        if (providedSignature == null || secret == null) {
            return false;
        }
        String calculated = calculateHmac(data, secret);
        return MessageDigest.isEqual(
                calculated.getBytes(StandardCharsets.UTF_8),
                providedSignature.getBytes(StandardCharsets.UTF_8));
    }
}
