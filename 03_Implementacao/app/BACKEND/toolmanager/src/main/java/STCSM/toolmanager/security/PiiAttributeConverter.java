package STCSM.toolmanager.security;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.io.InputStream;
import java.io.FileInputStream;
import java.util.Properties;

/**
 * JPA Attribute Converter that automatically encrypts PII (Personally Identifiable Information)
 * before storing it in the database and decrypts it when reading.
 * Uses AES-GCM (Authenticated Encryption with Associated Data) for strong security.
 */
@Converter
public class PiiAttributeConverter implements AttributeConverter<String, String> {

    private static final Logger log = LoggerFactory.getLogger(PiiAttributeConverter.class);
    
    private static final String ALGORITHM = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12; /** 96 bits is standard for GCM */
    private static final int GCM_TAG_LENGTH = 128; /** 128 bits authentication tag */
    
    /**
     * Master key for PII. In a real system, use an external KMS (e.g. AWS KMS, HashiCorp Vault).
     * Loaded exclusively from env.properties (PII_ENCRYPTION_KEY); the application refuses to
     * start without it — no hardcoded fallback (CWE-798).
     */
    private static final byte[] MASTER_KEY;

    static {
        /**
         * Prefer the PII_ENCRYPTION_KEY environment variable (used by CI and container
         * deployments, consistent with how JWT_SECRET/HMAC_SECRET are supplied); fall
         * back to the local env.properties file for developer machines. The application
         * still refuses to start if neither provides the key — no hardcoded fallback
         * (CWE-798).
         */
        String keyStr = System.getenv("PII_ENCRYPTION_KEY");
        if (keyStr == null || keyStr.isBlank()) {
            try (InputStream in = new FileInputStream("env.properties")) {
                Properties props = new Properties();
                props.load(in);
                keyStr = props.getProperty("PII_ENCRYPTION_KEY");
            } catch (Exception e) {
                log.warn("PII_ENCRYPTION_KEY not set in the environment and env.properties is not readable ({}).", e.getMessage());
            }
        }

        if (keyStr == null || keyStr.isBlank()) {
            throw new IllegalStateException("CRITICAL SECURITY ERROR: PII_ENCRYPTION_KEY is missing! " +
                                            "Provide it via the PII_ENCRYPTION_KEY environment variable or env.properties. " +
                                            "Cannot start application without the encryption key to protect GDPR PII data.");
        }
        
        /**
         * Ensure key is exactly 32 bytes long for AES-256
         */
        byte[] keyBytes = keyStr.getBytes(StandardCharsets.UTF_8);
        byte[] finalKey = new byte[32];
        System.arraycopy(keyBytes, 0, finalKey, 0, Math.min(keyBytes.length, 32));
        MASTER_KEY = finalKey;
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) {
            return null;
        }

        try {
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            
            /**
             * For JPA findByUsername to work, the encryption must be deterministic (same input = same output).
             * We derive a stable IV from the hash of the plaintext.
             */
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(attribute.getBytes(StandardCharsets.UTF_8));
            byte[] iv = new byte[GCM_IV_LENGTH];
            System.arraycopy(hash, 0, iv, 0, GCM_IV_LENGTH);
            
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            SecretKeySpec secretKey = new SecretKeySpec(MASTER_KEY, "AES");
            
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec);
            
            byte[] cipherText = cipher.doFinal(attribute.getBytes(StandardCharsets.UTF_8));
            
            /**
             * Prepend IV to ciphertext (we need the IV for decryption)
             */
            ByteBuffer byteBuffer = ByteBuffer.allocate(iv.length + cipherText.length);
            byteBuffer.put(iv);
            byteBuffer.put(cipherText);
            
            return Base64.getEncoder().encodeToString(byteBuffer.array());
            
        } catch (Exception e) {
            log.error("Error encrypting PII data", e);
            throw new RuntimeException("Failed to encrypt PII data", e);
        }
    }

    /**
     * A GCM-encrypted blob is Base64 of (12-byte IV + ciphertext + 16-byte tag),
     * so the smallest possible ciphertext decodes to at least IV + tag bytes.
     */
    private static final int MIN_ENCRYPTED_BYTES = GCM_IV_LENGTH + (GCM_TAG_LENGTH / 8);

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }

        /**
         * Legacy rows written before encryption was introduced hold raw plaintext
         * (e.g. "Ana", "carlos.melo@tap.pt"). Detect that quietly and return it
         * as-is instead of failing to decrypt it and spamming warnings on every read.
         */
        byte[] decoded = tryDecodeEncrypted(dbData);
        if (decoded == null) {
            return dbData;
        }

        try {
            ByteBuffer byteBuffer = ByteBuffer.wrap(decoded);
            byte[] iv = new byte[GCM_IV_LENGTH];
            byteBuffer.get(iv);

            byte[] cipherText = new byte[byteBuffer.remaining()];
            byteBuffer.get(cipherText);

            Cipher cipher = Cipher.getInstance(ALGORITHM);
            GCMParameterSpec parameterSpec = new GCMParameterSpec(GCM_TAG_LENGTH, iv);
            SecretKeySpec secretKey = new SecretKeySpec(MASTER_KEY, "AES");

            cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec);

            byte[] plainText = cipher.doFinal(cipherText);
            return new String(plainText, StandardCharsets.UTF_8);

        } catch (Exception e) {
            /**
             * The value looked like an encrypted blob but could not be decrypted:
             * this is a genuine problem (wrong key, corrupted data), so keep it at WARN.
             */
            log.warn("Error decrypting PII data. Returning stored value as-is.");
            return dbData;
        }
    }

    /**
     * Returns the decoded bytes if {@code value} plausibly holds one of our encrypted
     * blobs (valid Base64 that is long enough to contain an IV and GCM tag), or
     * {@code null} if it is clearly legacy plaintext. Used to avoid noisy decryption
     * attempts (and warnings) on un-migrated plaintext values.
     */
    private static byte[] tryDecodeEncrypted(String value) {
        try {
            byte[] decoded = Base64.getDecoder().decode(value);
            return decoded.length >= MIN_ENCRYPTED_BYTES ? decoded : null;
        } catch (IllegalArgumentException notBase64) {
            return null;
        }
    }
}