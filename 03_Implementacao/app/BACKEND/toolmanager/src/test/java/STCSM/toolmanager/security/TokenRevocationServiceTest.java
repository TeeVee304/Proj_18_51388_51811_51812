package STCSM.toolmanager.security;

import STCSM.toolmanager.model.RevokedToken;
import STCSM.toolmanager.repository.RevokedTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class TokenRevocationServiceTest {

    private static final String SECRET = "0123456789ABCDEF0123456789ABCDEF0123456789ABCDEF0123456789ABCD";

    @Mock
    private RevokedTokenRepository repository;

    private JwtService jwtService;
    private TokenRevocationService revocationService;
    private final Map<String, RevokedToken> store = new HashMap<>();

    @BeforeEach
    void setUp() {
        store.clear();
        jwtService = new JwtService(SECRET, "");
        revocationService = new TokenRevocationService(repository, jwtService);

        lenient().when(repository.save(any(RevokedToken.class))).thenAnswer(invocation -> {
            RevokedToken token = invocation.getArgument(0);
            store.put(token.getJti(), token);
            return token;
        });
        lenient().when(repository.existsById(anyString())).thenAnswer(invocation ->
                store.containsKey(invocation.<String>getArgument(0)));
    }

    @Test
    void generatedTokensCarryUniqueJti() {
        String jti1 = jwtService.extractJti(jwtService.generateToken("a@tap.pt"));
        String jti2 = jwtService.extractJti(jwtService.generateToken("a@tap.pt"));

        assertNotNull(jti1);
        assertNotNull(jti2);
        assertFalse(jti1.equals(jti2));
    }

    @Test
    void revokedTokenIsReportedRevoked() {
        String token = jwtService.generateToken("a@tap.pt");
        String jti = jwtService.extractJti(token);

        assertFalse(revocationService.isRevoked(jti));
        revocationService.revoke(token);
        assertTrue(revocationService.isRevoked(jti));
    }

    @Test
    void otherTokensRemainValidAfterOneRevocation() {
        String revoked = jwtService.generateToken("a@tap.pt");
        String active = jwtService.generateToken("a@tap.pt");

        revocationService.revoke(revoked);

        assertTrue(revocationService.isRevoked(jwtService.extractJti(revoked)));
        assertFalse(revocationService.isRevoked(jwtService.extractJti(active)));
    }

    @Test
    void malformedTokenDoesNotThrowOnRevoke() {
        revocationService.revoke("not-a-jwt");
        assertFalse(revocationService.isRevoked(null));
        assertFalse(revocationService.isRevoked(""));
    }
}
