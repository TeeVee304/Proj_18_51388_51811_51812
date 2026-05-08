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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

/**
 * Filter for Hardware/Cabinet events.
 * 
 * Instead of JWT, it uses HMAC SHA-256 to verify message integrity and origin.
 * If valid, it assigns ROLE_TECHNICIAN to the request.
 */
@Component
public class HmacSecurityFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(HmacSecurityFilter.class);
    private final HmacService hmacService;
    private final AuditService auditService;
    private final String sharedSecret;

    public HmacSecurityFilter(HmacService hmacService, 
                              AuditService auditService,
                              @Value("${stcsm.security.hmac-secret}") String sharedSecret) {
        this.hmacService = hmacService;
        this.auditService = auditService;
        this.sharedSecret = sharedSecret;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getRequestURI();
        String signature = request.getHeader("X-STC-Signature");
        String timestamp = request.getHeader("X-STC-Timestamp");
        
        if (path.startsWith("/cabinets") || path.startsWith("/collaborators")) {
            logger.info("HMAC Check - Path: {}, Sig: {}, TS: {}", path, signature, timestamp);
        }

        // Apply HMAC check if headers are present
        if (signature != null && timestamp != null) {
            CachedBodyHttpServletRequest wrappedRequest = new CachedBodyHttpServletRequest(request);

            // Anti-replay: 5 minute window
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

            String body = new String(wrappedRequest.getCachedBody(), StandardCharsets.UTF_8);
            String dataToVerify = timestamp + body;
            
            if (hmacService.verifyHmac(dataToVerify, sharedSecret, signature)) {
                logger.info("HMAC validation success for path: {}", path);
                // We could also audit the success here if desired, but usually we audit the specific event in the controller.
                
                // HMAC is valid! We set the security context so Spring Security sees this as authenticated.
                // We use a dummy principal "HARDWARE" and role "TECHNICIAN".
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        "HARDWARE", 
                        null, 
                        Collections.singletonList(new SimpleGrantedAuthority("ROLE_TECHNICIAN"))
                );
                SecurityContextHolder.getContext().setAuthentication(auth);
                
                filterChain.doFilter(wrappedRequest, response);
            } else {
                logger.error("HMAC validation failure for path: {}. Signature: {}. Timestamp: {}", path, signature, timestamp);
                auditService.log("HARDWARE", "SECURITY_FAILURE", path, "FAILURE", "Invalid HMAC signature", request);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                response.getWriter().write("Invalid HMAC Signature");
                return; // INTERRUPT EXECUTION HERE
            }
        } else {
            // No HMAC headers, proceed to other filters (like JWT)
            filterChain.doFilter(request, response);
        }
    }
}
