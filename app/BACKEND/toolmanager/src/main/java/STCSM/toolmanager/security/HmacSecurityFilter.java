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
import STCSM.toolmanager.repository.CabinetRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
    private final CabinetRepository cabinetRepository;
    private final String sharedSecret;
    private final Cache<String, Boolean> usedNonces = Caffeine.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .maximumSize(10_000)
            .build();

    private static final Pattern CABINET_ID_PATTERN = Pattern.compile("^/cabinets/([^/]+)(/.*)?$");


    /**
     * Constructs the filter.
     *
     * @param hmacService the service to calculate and verify HMACs
     * @param auditService the service for logging security events
     * @param cabinetRepository repository used to resolve per-cabinet HMAC secrets
     * @param sharedSecret the shared secret for HMAC generation
     */
    public HmacSecurityFilter(HmacService hmacService, AuditService auditService,
                              CabinetRepository cabinetRepository,
                              @Value("${stcsm.security.hmac-secret}") String sharedSecret) {
        this.hmacService = hmacService;
        this.auditService = auditService;
        this.cabinetRepository = cabinetRepository;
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

    private List<String> resolveCandidateSecrets(String path) {
        List<String> candidates = new ArrayList<>();
        Matcher matcher = CABINET_ID_PATTERN.matcher(path);
        if (matcher.matches()) {
            String cabinetId = matcher.group(1);
            cabinetRepository.findById(cabinetId)
                    .map(cabinet -> cabinet.getHmacSecret())
                    .filter(secret -> secret != null && !secret.isBlank())
                    .ifPresent(candidates::add);
        }
        candidates.add(sharedSecret);
        return candidates;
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

            boolean valid = resolveCandidateSecrets(path).stream()
                    .anyMatch(secret -> hmacService.verifyHmac(dataToVerify, secret, signature));

            if (valid) {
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
