package STCSM.toolmanager.security;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Properties;

@Service
public class SnapshotSigningService {

    private static final Logger log = LoggerFactory.getLogger(SnapshotSigningService.class);
    private static final String ALGORITHM = "RSA";
    private static final String SIGNATURE_ALGORITHM = "SHA256withRSA";

    private final String configuredPrivateKey;
    private final String configuredPublicKey;
    private final String keyFilePath;

    private PrivateKey privateKey;
    private PublicKey publicKey;

    public SnapshotSigningService(
            @Value("${stcsm.security.snapshot-private-key:}") String configuredPrivateKey,
            @Value("${stcsm.security.snapshot-public-key:}") String configuredPublicKey,
            @Value("${stcsm.security.snapshot-key-file:integrity-keys.properties}") String keyFilePath) {
        this.configuredPrivateKey = configuredPrivateKey;
        this.configuredPublicKey = configuredPublicKey;
        this.keyFilePath = keyFilePath;
    }

    @PostConstruct
    void init() {
        try {
            if (!configuredPrivateKey.isBlank() && !configuredPublicKey.isBlank()) {
                loadFromBase64(configuredPrivateKey, configuredPublicKey);
                log.info("Snapshot signing keys loaded from configuration.");
                return;
            }
            Path path = Path.of(keyFilePath);
            if (Files.exists(path)) {
                Properties props = new Properties();
                try (var in = Files.newInputStream(path)) {
                    props.load(in);
                }
                loadFromBase64(props.getProperty("private.key"), props.getProperty("public.key"));
                log.info("Snapshot signing keys loaded from {}.", path.toAbsolutePath());
                return;
            }
            generateAndPersist(path);
        } catch (Exception e) {
            log.error("Failed to initialise snapshot signing keys; falling back to an in-memory keypair.", e);
            generateInMemory();
        }
    }

    private void loadFromBase64(String privateB64, String publicB64) throws Exception {
        KeyFactory factory = KeyFactory.getInstance(ALGORITHM);
        this.privateKey = factory.generatePrivate(
                new PKCS8EncodedKeySpec(Base64.getDecoder().decode(privateB64)));
        this.publicKey = factory.generatePublic(
                new X509EncodedKeySpec(Base64.getDecoder().decode(publicB64)));
    }

    private KeyPair newKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance(ALGORITHM);
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    private void generateAndPersist(Path path) throws Exception {
        KeyPair pair = newKeyPair();
        this.privateKey = pair.getPrivate();
        this.publicKey = pair.getPublic();

        Properties props = new Properties();
        props.setProperty("private.key", Base64.getEncoder().encodeToString(privateKey.getEncoded()));
        props.setProperty("public.key", Base64.getEncoder().encodeToString(publicKey.getEncoded()));
        try (var out = Files.newOutputStream(path)) {
            props.store(out, "STCSM integrity snapshot signing keys - keep the private key secret");
        }
        log.warn("Generated a new snapshot signing keypair at {}. Keep this file out of version control and back up the private key offline.",
                path.toAbsolutePath());
        log.info("Snapshot signing public key (base64 X509): {}", getPublicKeyBase64());
    }

    private void generateInMemory() {
        try {
            KeyPair pair = newKeyPair();
            this.privateKey = pair.getPrivate();
            this.publicKey = pair.getPublic();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to generate snapshot signing keypair", e);
        }
    }

    public String sign(String data) {
        try {
            Signature signature = Signature.getInstance(SIGNATURE_ALGORITHM);
            signature.initSign(privateKey);
            signature.update(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signature.sign());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to sign snapshot payload", e);
        }
    }

    public boolean verify(String data, String signatureB64) {
        if (signatureB64 == null || signatureB64.isBlank()) {
            return false;
        }
        try {
            Signature signature = Signature.getInstance(SIGNATURE_ALGORITHM);
            signature.initVerify(publicKey);
            signature.update(data.getBytes(StandardCharsets.UTF_8));
            return signature.verify(Base64.getDecoder().decode(signatureB64));
        } catch (Exception e) {
            return false;
        }
    }

    public String getPublicKeyBase64() {
        return Base64.getEncoder().encodeToString(publicKey.getEncoded());
    }
}
