package STCSM.toolmanager.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Per-client-IP rate limiting for the hardware ({@code /cabinets}) and
 * administrative ({@code /admin}) surfaces, complementing the existing login
 * throttling. Bounds brute-force, scraping and denial-of-service pressure on the
 * most sensitive endpoints (OWASP ASVS V11.1 / API4:2023 Unrestricted Resource
 * Consumption). Limits are deliberately generous so normal cabinet heartbeats and
 * operator actions are never throttled.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    private final int cabinetsPerMinute;
    private final int adminPerMinute;

    private final Cache<String, Bucket> cabinetBuckets = Caffeine.newBuilder()
            .expireAfterAccess(10, TimeUnit.MINUTES).maximumSize(100_000).build();
    private final Cache<String, Bucket> adminBuckets = Caffeine.newBuilder()
            .expireAfterAccess(10, TimeUnit.MINUTES).maximumSize(100_000).build();

    public RateLimitFilter(int cabinetsPerMinute, int adminPerMinute) {
        this.cabinetsPerMinute = cabinetsPerMinute;
        this.adminPerMinute = adminPerMinute;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        Cache<String, Bucket> cache = null;
        int limit = 0;
        if (path != null && (path.equals("/cabinets") || path.startsWith("/cabinets/"))) {
            cache = cabinetBuckets;
            limit = cabinetsPerMinute;
        } else if (path != null && (path.equals("/admin") || path.startsWith("/admin/"))) {
            cache = adminBuckets;
            limit = adminPerMinute;
        }

        if (cache != null) {
            final int capacity = limit;
            Bucket bucket = cache.get(clientIp(request), ip -> Bucket.builder()
                    .addLimit(Bandwidth.builder()
                            .capacity(capacity)
                            .refillGreedy(capacity, Duration.ofMinutes(1))
                            .build())
                    .build());
            if (!bucket.tryConsume(1)) {
                log.warn("Rate limit exceeded for {} on {}", clientIp(request), path);
                response.setStatus(429);
                response.setContentType("application/json");
                response.getWriter().write("{\"error\":\"Too many requests. Please slow down.\"}");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    /**
     * Resolves the client IP used to key rate-limit buckets. We deliberately use the
     * container-resolved remote address rather than reading {@code X-Forwarded-For}
     * ourselves: honouring a client-supplied header here would let anyone reset their
     * own rate-limit bucket by spoofing the header. When the app runs behind a trusted
     * proxy, {@code server.forward-headers-strategy} makes {@code getRemoteAddr()}
     * return the real client IP centrally, so this stays correct in both topologies.
     */
    private String clientIp(HttpServletRequest request) {
        return request.getRemoteAddr();
    }
}
