package STCSM.toolmanager.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HmacServiceTest {

    private final HmacService hmacService = new HmacService();

    @Test
    void validSignatureVerifiesSuccessfully() {
        String data = "1700000000000nonce-1{\"foo\":\"bar\"}";
        String secret = "test-secret";
        String signature = hmacService.calculateHmac(data, secret);

        assertTrue(hmacService.verifyHmac(data, secret, signature));
    }

    @Test
    void tamperedDataFailsVerification() {
        String secret = "test-secret";
        String signature = hmacService.calculateHmac("original-data", secret);

        assertFalse(hmacService.verifyHmac("tampered-data", secret, signature));
    }

    @Test
    void wrongSecretFailsVerification() {
        String data = "some-data";
        String signature = hmacService.calculateHmac(data, "secret-a");

        assertFalse(hmacService.verifyHmac(data, "secret-b", signature));
    }

    @Test
    void missingSignatureFailsVerification() {
        assertFalse(hmacService.verifyHmac("data", "secret", null));
    }
}
