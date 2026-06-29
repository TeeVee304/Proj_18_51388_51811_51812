package STCSM.toolmanager.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * Filter that intercepts requests to hardware-related endpoints to verify HMAC signatures.
 * Ensures that requests from the cabinet hardware are authentic.
 */
@Component
public class HmacSecurityFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(HmacSecurityFilter.class);
    private final HmacService hmacService;
    private final AuditService auditService;
    private final String sharedSecret;
    private final Cache<String, Boolean> usedNonces = Caffeine.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .maximumSize(10_000)
            .build();

    
    /**
     * Constructs the filter.
     *
     * @param hmacService the service to calculate and verify HMACs
     * @param auditService the service for logging security events
     * @param sharedSecret the shared secret for HMAC generation
     */
    public HmacSecurityFilter(HmacService hmacService, AuditService auditService, 
                              @Value("${stcsm.security.hmac-secret}") String sharedSecret) {
        this.hmacService = hmacService;
        this.auditService = auditService;
        this.sharedSecret = sharedSecret;
    }

    private static final java.util.Set<String> HMAC_REQUIRED_PATHS = java.util.Set.of("/cabinets", "/employees");

    /**
     * Checks if the requested path requires HMAC verification.
     *
     * @param path the request URI path
     * @return true if HMAC verification is required
     */
    private boolean requiresHmac(String path) {
        return HMAC_REQUIRED_PATHS.stream().anyMatch(path::startsWith);
    }

    /**
     * Intercepts incoming requests to perform HMAC signature validation.
     *
     * @param request the HTTP request
     * @param response the HTTP response
     * @param filterChain the filter chain
     * @throws ServletException if a servlet error occurs
     * @throws IOException if an I/O error occurs
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) 
            throws ServletException, IOException {

        
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        
        if (SecurityContextHolder.getContext().getAuthentication() != null &&
            SecurityContextHolder.getContext().getAuthentication().isAuthenticated()) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        String signature = request.getHeader("X-STC-Signature");
        String timestamp = request.getHeader("X-STC-Timestamp");
        String nonce = request.getHeader("X-STC-Nonce");

        if (requiresHmac(path)) {
            if (signature == null || timestamp == null || nonce == null) {
                auditService.log("HARDWARE", "SECURITY_FAILURE", path, "FAILURE", "Missing HMAC headers", request);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("Missing HMAC headers");
                return;
            }
        }

        if (signature != null && timestamp != null) {
            CachedBodyHttpServletRequest wrappedRequest = new CachedBodyHttpServletRequest(request);

            
            try {
                long requestTime = Long.parseLong(timestamp);
                long now = System.currentTimeMillis();
                if (Math.abs(now - requestTime) > 300000) {
                    logger.warn("HMAC rejection: Request expired for path {}. Delta: {}ms", path, (now - requestTime));
                    auditService.log("HARDWARE", "SECURITY_FAILURE", path, "FAILURE", "Timestamp expired", request);
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.getWriter().write("Request expired (Timestamp)");
                    return;
                }
            } catch (NumberFormatException e) {
                auditService.log("HARDWARE", "SECURITY_FAILURE", path, "FAILURE", "Invalid timestamp format", request);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("Invalid Timestamp format");
                return;
            }

            if (nonce == null || nonce.isBlank()) {
                auditService.log("HARDWARE", "SECURITY_FAILURE", path, "FAILURE", "Missing nonce", request);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("Missing X-STC-Nonce");
                return;
            }
            if (usedNonces.getIfPresent(nonce) != null) {
                auditService.log("HARDWARE", "SECURITY_FAILURE", path, "FAILURE", "Replay detected: nonce=" + nonce, request);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("Replay detected");
                return;
            }

            byte[] bodyBytes = wrappedRequest.getCachedBody();
            String body = new String(bodyBytes, StandardCharsets.UTF_8);
            String dataToVerify = timestamp + nonce + body;

            if (hmacService.verifyHmac(dataToVerify, sharedSecret, signature)) {
                usedNonces.put(nonce, Boolean.TRUE);
                logger.info("HMAC validation success for path: {}", path);

                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        "HARDWARE", null, Collections.singletonList(new SimpleGrantedAuthority("ROLE_TECHNICIAN")));
                SecurityContextHolder.getContext().setAuthentication(auth);

                filterChain.doFilter(wrappedRequest, response);
            } else {
                logger.error("HMAC validation failure for path: {}. Signature: {}. Timestamp: {}", path, signature, timestamp);
                auditService.log("HARDWARE", "SECURITY_FAILURE", path, "FAILURE", "Invalid HMAC signature", request);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("Invalid HMAC Signature");
                return;
            }
        } else {
            filterChain.doFilter(request, response);
        }
    }
}
