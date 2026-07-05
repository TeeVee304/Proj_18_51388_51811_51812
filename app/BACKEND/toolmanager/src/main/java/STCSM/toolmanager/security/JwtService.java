package STCSM.toolmanager.security;

import STCSM.toolmanager.infrastructure.HashUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;


/**
 * Service managing JWT creation, parsing, and validation.
 *
 * <p><b>Key rotation.</b> Tokens are signed with the <em>primary</em> key and
 * carry its key id ({@code kid}) in the JWS header (industry practice; see
 * RFC&nbsp;7515 §4.1.4 and NIST&nbsp;SP&nbsp;800-57 on key management). During a
 * rotation window an operator sets {@code stcsm.security.jwt-secret} to the new
 * key and {@code stcsm.security.jwt-secret-previous} to the old one: new tokens
 * use the new key while tokens still signed with the previous key keep verifying
 * until they expire, so a rotation never forces every user to re-authenticate.
 */
@Service
public class JwtService {

    private static final long EXPIRATION_TIME = 1000 * 60 * 60 * 8;

    /** Ordered {kid -> key}; the first entry is the primary (signing) key. */
    private final Map<String, SecretKey> keysByKid = new LinkedHashMap<>();
    private final SecretKey primaryKey;
    private final String primaryKid;


    /**
     * Constructs the JwtService.
     *
     * @param primarySecret  the current signing secret
     * @param previousSecret an optional previous secret kept valid for verification
     *                       during a rotation window (blank when not rotating)
     */
    public JwtService(@Value("${stcsm.security.jwt-secret}") String primarySecret,
                      @Value("${stcsm.security.jwt-secret-previous:}") String previousSecret) {
        this.primaryKey = Keys.hmacShaKeyFor(primarySecret.getBytes(StandardCharsets.UTF_8));
        this.primaryKid = kid(primarySecret);
        keysByKid.put(primaryKid, primaryKey);
        if (previousSecret != null && !previousSecret.isBlank()
                && !previousSecret.equals(primarySecret)) {
            keysByKid.put(kid(previousSecret), Keys.hmacShaKeyFor(previousSecret.getBytes(StandardCharsets.UTF_8)));
        }
    }

    /** Stable, non-reversible key id derived from the secret. */
    private static String kid(String secret) {
        return HashUtil.sha256Hex(secret).substring(0, 16);
    }


    /**
     * Extracts the username (subject) from a given JWT token.
     *
     * @param token the JWT token
     * @return the username
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }


    /**
     * Extracts a specific claim from a given JWT token.
     *
     * @param <T> the type of the claim
     * @param token the JWT token
     * @param claimsResolver a function to extract the claim
     * @return the extracted claim
     */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }


    /**
     * Generates a JWT token for a user with additional claims.
     *
     * @param username the username
     * @param extraClaims map of additional claims
     * @return the generated JWT token
     */
    public String generateToken(String username, Map<String, Object> extraClaims) {
        return Jwts.builder()
                .header().keyId(primaryKid).and()
                .claims(extraClaims)
                .id(UUID.randomUUID().toString())
                .subject(username)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .signWith(primaryKey)
                .compact();
    }

    public String extractJti(String token) {
        return extractClaim(token, Claims::getId);
    }

    public Instant extractExpirationInstant(String token) {
        return extractExpiration(token).toInstant();
    }


    /**
     * Generates a JWT token for a user.
     *
     * @param username the username
     * @return the generated JWT token
     */
    public String generateToken(String username) {
        return generateToken(username, new HashMap<>());
    }


    /**
     * Validates if a token belongs to a specific user and is not expired.
     *
     * @param token the JWT token
     * @param expectedUsername the expected username
     * @return true if valid, false otherwise
     */
    public boolean isTokenValid(String token, String expectedUsername) {
        final String username = extractUsername(token);
        return (username.equals(expectedUsername)) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    private Claims extractAllClaims(String token) {
        JwtException last = null;
        for (SecretKey candidate : candidateKeys(token)) {
            try {
                return Jwts.parser()
                        .verifyWith(candidate)
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();
            } catch (JwtException e) {
                last = e;
            }
        }
        throw last != null ? last : new JwtException("No signing key available to verify token");
    }

    /**
     * Returns the keys to try for a token: the one matching its {@code kid} if we
     * recognise it, otherwise every known key (primary first) so that legacy
     * tokens without a kid, or tokens from an ongoing rotation, still verify.
     */
    private Collection<SecretKey> candidateKeys(String token) {
        String kid = peekKid(token);
        if (kid != null) {
            SecretKey match = keysByKid.get(kid);
            if (match != null) {
                return List.of(match);
            }
        }
        return keysByKid.values();
    }

    /** Reads the {@code kid} from the JWS header without verifying the signature. */
    private String peekKid(String token) {
        try {
            int dot = token.indexOf('.');
            if (dot <= 0) {
                return null;
            }
            String headerJson = new String(Base64.getUrlDecoder().decode(token.substring(0, dot)),
                    StandardCharsets.UTF_8);
            int i = headerJson.indexOf("\"kid\"");
            if (i < 0) {
                return null;
            }
            int colon = headerJson.indexOf(':', i);
            int q1 = headerJson.indexOf('"', colon + 1);
            int q2 = headerJson.indexOf('"', q1 + 1);
            if (q1 < 0 || q2 < 0) {
                return null;
            }
            return headerJson.substring(q1 + 1, q2);
        } catch (RuntimeException e) {
            return null;
        }
    }
}
