package STCSM.toolmanager.security;

import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRET = "0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCD";

    private JwtService newService() {
        return new JwtService(SECRET);
    }

    @Test
    void generatesTokenValidForItsOwner() {
        JwtService jwtService = newService();
        String token = jwtService.generateToken("alice@tap.pt");

        assertTrue(jwtService.isTokenValid(token, "alice@tap.pt"));
        assertEquals("alice@tap.pt", jwtService.extractUsername(token));
    }

    @Test
    void rejectsTokenForDifferentUsername() {
        JwtService jwtService = newService();
        String token = jwtService.generateToken("alice@tap.pt");

        assertFalse(jwtService.isTokenValid(token, "bob@tap.pt"));
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {
        JwtService issuer = new JwtService(SECRET);
        JwtService verifier = new JwtService("FFFFFFFFFFFFFFFF0123456789ABCDEF0123456789ABCDEF0123456789ABCD");
        String token = issuer.generateToken("alice@tap.pt");

        assertThrows(SignatureException.class, () -> verifier.extractUsername(token));
    }
}
