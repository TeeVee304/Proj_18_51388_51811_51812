package STCSM.toolmanager.security;

import org.springframework.stereotype.Service;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

@Service
public class HmacService {

    private static final String ALGORITHM = "HmacSHA256";

    /**
     * Calcula o HMAC de uma mensagem usando uma chave secreta.
     */
    public String calculateHmac(String data, String secret) {
        try {
            System.out.println("\n-------DATA HMACService CALC HMAC:  " +data);
            SecretKeySpec secretKeySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM);
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(secretKeySpec);
            byte[] hmacBytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hmacBytes);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new RuntimeException("Failed to calculate HMAC", e);
        }
    }

    /**
     * Valida se a assinatura fornecida corresponde ao payload e segredo.
     */
    public boolean verifyHmac(String data, String secret, String providedSignature) {

        if (providedSignature == null || secret == null)
            return false;
        String calculated = calculateHmac(data, secret);

        System.out.println("\n-------- BACKEND DATA VERIFY = " + data);
        System.out.println("\n--------CALCULATED HMAC VERIFY= " + calculated);

        System.out.println("\n--------secret= " + secret);
        System.out.println("\n-------- RECEIVED SIGN VERIFY= " + providedSignature);




        return MessageDigest.isEqual(
                calculated.getBytes(StandardCharsets.UTF_8),
                providedSignature.getBytes(StandardCharsets.UTF_8));
    }
}
