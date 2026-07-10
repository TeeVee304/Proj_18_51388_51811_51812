package STCSM.toolmanager.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnapshotSigningServiceTest {

    @TempDir
    Path tempDir;

    private SnapshotSigningService newService(String fileName) {
        SnapshotSigningService service = new SnapshotSigningService(
                "", "", tempDir.resolve(fileName).toString());
        service.init();
        return service;
    }

    @Test
    void signAndVerifyRoundTrip() {
        SnapshotSigningService service = newService("keys1.properties");
        String payload = "42|100|abc123|2026-07-02T10:00";
        String signature = service.sign(payload);

        assertTrue(service.verify(payload, signature));
    }

    @Test
    void tamperedPayloadFailsVerification() {
        SnapshotSigningService service = newService("keys2.properties");
        String signature = service.sign("original-payload");

        assertFalse(service.verify("tampered-payload", signature));
    }

    @Test
    void missingSignatureFailsVerification() {
        SnapshotSigningService service = newService("keys3.properties");

        assertFalse(service.verify("payload", null));
        assertFalse(service.verify("payload", ""));
        assertFalse(service.verify("payload", "not-base64!!!"));
    }

    @Test
    void keysPersistAcrossRestarts() {
        SnapshotSigningService first = newService("keys4.properties");
        String signature = first.sign("stable-payload");

        SnapshotSigningService second = newService("keys4.properties");

        assertTrue(second.verify("stable-payload", signature));
    }

    @Test
    void differentKeypairsDoNotCrossVerify() {
        SnapshotSigningService serviceA = newService("keysA.properties");
        SnapshotSigningService serviceB = newService("keysB.properties");
        String signature = serviceA.sign("payload");

        assertFalse(serviceB.verify("payload", signature));
    }

    @Test
    void exposesPublicKey() {
        SnapshotSigningService service = newService("keys5.properties");
        assertNotNull(service.getPublicKeyBase64());
        assertFalse(service.getPublicKeyBase64().isBlank());
    }
}
