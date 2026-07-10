package STCSM.toolmanager.security;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRET = "0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCD";
    private static final String NEW_SECRET = "FFFFFFFFFFFFFFFF0123456789ABCDEF0123456789ABCDEF0123456789ABCD";

    private JwtService newService() {
        return new JwtService(SECRET, "");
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
        JwtService issuer = new JwtService(SECRET, "");
        JwtService verifier = new JwtService(NEW_SECRET, "");
        String token = issuer.generateToken("alice@tap.pt");

        assertThrows(JwtException.class, () -> verifier.extractUsername(token));
    }

    @Test
    void validatesTokenFromPreviousKeyDuringRotation() {
        /**
         * A token issued before rotation (signed with the old secret)...
         */
        JwtService before = new JwtService(SECRET, "");
        String legacyToken = before.generateToken("alice@tap.pt");

        /**
         * ...must still verify after rotation, while the old key is kept as previous.
         */
        JwtService rotated = new JwtService(NEW_SECRET, SECRET);
        assertTrue(rotated.isTokenValid(legacyToken, "alice@tap.pt"));

        /**
         * New tokens are signed with the new primary key.
         */
        String newToken = rotated.generateToken("alice@tap.pt");
        JwtService onlyNewKey = new JwtService(NEW_SECRET, "");
        assertTrue(onlyNewKey.isTokenValid(newToken, "alice@tap.pt"));
    }

    @Test
    void rejectsTokenOncePreviousKeyIsRetired() {
        JwtService before = new JwtService(SECRET, "");
        String legacyToken = before.generateToken("alice@tap.pt");

        /**
         * After the rotation window closes (previous key removed) the old token fails.
         */
        JwtService afterWindow = new JwtService(NEW_SECRET, "");
        assertThrows(JwtException.class, () -> afterWindow.extractUsername(legacyToken));
    }
}