package STCSM.toolmanager.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;


/**
 * Service managing JWT creation, parsing, and validation.
 */
@Service
public class JwtService {

    private final SecretKey key;
    private static final long EXPIRATION_TIME = 1000 * 60 * 60 * 8; 

    
    /**
     * Constructs the JwtService.
     *
     * @param secretString the secret key used for signing JWTs
     */
    public JwtService(@org.springframework.beans.factory.annotation.Value("${stcsm.security.jwt-secret}") String secretString) {
        this.key = Keys.hmacShaKeyFor(secretString.getBytes(StandardCharsets.UTF_8));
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
                .claims(extraClaims)
                .id(UUID.randomUUID().toString())
                .subject(username)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .signWith(key)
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
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
