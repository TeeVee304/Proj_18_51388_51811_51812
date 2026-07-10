package STCSM.toolmanager.controller;

import STCSM.toolmanager.security.AuditService;
import STCSM.toolmanager.security.JwtService;
import STCSM.toolmanager.security.TokenRevocationService;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.http.HttpServletRequest;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeUnit;


/**
 * Controller handling authentication and JWT generation.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final AuditService auditService;
    private final TokenRevocationService tokenRevocationService;
    private final STCSM.toolmanager.repository.EmployeeRepository employeeRepository;
    private final boolean cookieSecure;
    private final String cookieSameSite;
    private final int loginIpRateLimit;
    private final int loginUsernameRateLimit;


    private final Cache<String, Bucket> buckets = Caffeine.newBuilder()
            .expireAfterAccess(10, TimeUnit.MINUTES)
            .build();

    private final Cache<String, Bucket> usernameBuckets = Caffeine.newBuilder()
            .expireAfterAccess(15, TimeUnit.MINUTES)
            .build();

    /**
     * Constructs the controller.
     *
     * @param jwtService service for generating JSON Web Tokens
     * @param authenticationManager manager handling authentication
     * @param auditService service for logging security events
     */
    public AuthController(JwtService jwtService, AuthenticationManager authenticationManager, AuditService auditService,
                          TokenRevocationService tokenRevocationService,
                          STCSM.toolmanager.repository.EmployeeRepository employeeRepository,
                          @org.springframework.beans.factory.annotation.Value("${stcsm.security.cookie-secure:true}") boolean cookieSecure,
                          @org.springframework.beans.factory.annotation.Value("${stcsm.security.cookie-same-site:Lax}") String cookieSameSite,
                          @org.springframework.beans.factory.annotation.Value("${stcsm.security.login-ip-rate-limit:5}") int loginIpRateLimit,
                          @org.springframework.beans.factory.annotation.Value("${stcsm.security.login-username-rate-limit:10}") int loginUsernameRateLimit) {
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
        this.auditService = auditService;
        this.tokenRevocationService = tokenRevocationService;
        this.employeeRepository = employeeRepository;
        this.cookieSecure = cookieSecure;
        this.cookieSameSite = cookieSameSite;
        this.loginIpRateLimit = loginIpRateLimit;
        this.loginUsernameRateLimit = loginUsernameRateLimit;
    }

    private ResponseCookie buildJwtCookie(String value, Duration maxAge) {
        return ResponseCookie.from("stcsm_jwt", value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path("/")
                .maxAge(maxAge)
                .build();
    }

    /**
     * Retrieves the rate-limiting bucket for a given client IP.
     *
     * @param ip the client IP address
     * @return the rate-limiting bucket
     */
    private Bucket getBucket(String ip) {
        return buckets.get(ip, key -> Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(loginIpRateLimit)
                        .refillIntervally(loginIpRateLimit, Duration.ofMinutes(1))
                        .build())
                .build());
    }

    private Bucket getUsernameBucket(String username) {
        return usernameBuckets.get(username, key -> Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(loginUsernameRateLimit)
                        .refillIntervally(loginUsernameRateLimit, Duration.ofMinutes(15))
                        .build())
                .build());
    }

    
    /**
     * Authenticates user credentials and returns a JWT if successful.
     * Enforces rate limiting per IP address.
     *
     * @param request the user credentials
     * @param httpRequest the incoming HTTP request
     * @return ResponseEntity containing token and role, or an error message
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String ip = httpRequest.getRemoteAddr();
        Bucket bucket = getBucket(ip);
        if (!bucket.tryConsume(1)) {
            return ResponseEntity.status(429).body(Map.of("error", "Too many login attempts. Try again later."));
        }

        String username = request.getUsername();
        Bucket usernameBucket = getUsernameBucket(username);
        if (usernameBucket.getAvailableTokens() <= 0) {
            auditService.log(username, "LOGIN", "AUTH", "FAILURE", "Account temporarily throttled after repeated failed attempts", httpRequest);
            return ResponseEntity.status(429).body(Map.of("error", "Too many failed attempts for this account. Try again later."));
        }

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(username, request.getPassword())
            );

            UserDetails user = (UserDetails) authentication.getPrincipal();
            String role = user.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");

            /**
             * A temporary/admin-set password must be rotated before the account can
             * be used. Carry that state in the token (pwd_reset) so the stateless
             * filter can enforce it, and surface it to the SPA so it can redirect.
             */
            boolean mustChangePassword = employeeRepository.findByUsername(user.getUsername())
                    .map(e -> Boolean.TRUE.equals(e.getMustChangePassword()))
                    .orElse(false);

            String token = mustChangePassword
                    ? jwtService.generateToken(user.getUsername(), Map.of("pwd_reset", true))
                    : jwtService.generateToken(user.getUsername());

            ResponseCookie cookie = buildJwtCookie(token, Duration.ofHours(8));

            auditService.log(user.getUsername(), "LOGIN", "AUTH", "SUCCESS", "Login successful, role=" + role, httpRequest);

            return ResponseEntity.ok()
                    .header(HttpHeaders.SET_COOKIE, cookie.toString())
                    .body(Map.of(
                            "username", user.getUsername(),
                            "role", role,
                            "mustChangePassword", mustChangePassword
                    ));

        } catch (BadCredentialsException e) {
            usernameBucket.tryConsume(1);
            auditService.log(username, "LOGIN", "AUTH", "FAILURE", "Invalid credentials", httpRequest);
            return ResponseEntity.status(401).body(Map.of("error", "Invalid credentials"));
        } catch (Exception e) {
            /**
             * Keep throttling this account (rate limiting) but do not surface the raw
             * exception message: unlike the rest of the API (see GlobalExceptionHandler),
             * this endpoint is reachable by anonymous callers, so leaking internal
             * exception text would be an information disclosure risk. Log server-side
             * instead and return a generic message.
             */
            usernameBucket.tryConsume(1);
            log.warn("Unexpected authentication failure: {}", e.getMessage());
            return ResponseEntity.status(401).body(Map.of("error", "Invalid credentials"));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest httpRequest) {
        String token = extractToken(httpRequest);
        if (token != null) {
            String username = "unknown";
            try {
                username = jwtService.extractUsername(token);
            } catch (Exception e) {
                log.debug("Could not extract username from token during logout", e);
            }
            tokenRevocationService.revoke(token);
            auditService.log(username, "LOGOUT", "AUTH", "SUCCESS", "Session terminated", httpRequest);
        }
        ResponseCookie cookie = buildJwtCookie("", Duration.ZERO);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }

    private String extractToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }
        if (request.getCookies() != null) {
            for (jakarta.servlet.http.Cookie cookie : request.getCookies()) {
                if ("stcsm_jwt".equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }


    /**
     * DTO containing user credentials for login.
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LoginRequest {
        private String username;
        private String password;
    }
}