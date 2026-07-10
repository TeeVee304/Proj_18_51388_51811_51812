package STCSM.toolmanager.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * CSRF defence for the cookie-authenticated SPA, using the OWASP "custom request
 * header" pattern (OWASP CSRF Prevention Cheat Sheet; ASVS V4.2).
 *
 * <p>A cross-site attacker can make the browser send the {@code stcsm_jwt} cookie
 * automatically, but cannot set a custom header on a cross-origin request without
 * a CORS pre-flight — which our tight CORS policy rejects. So every state-changing
 * request that authenticates <em>via the cookie</em> must also carry {@code X-STC-CSRF}.
 *
 * <p>Requests that do not rely on the ambient cookie are exempt because they are
 * not forgeable this way:
 * <ul>
 *   <li>Bearer-token API clients (header {@code Authorization}) — the attacker
 *       cannot read/replay the token.</li>
 *   <li>Hardware calls signed with HMAC (header {@code X-STC-Signature}).</li>
 *   <li>Safe methods (GET/HEAD/OPTIONS) and login (no session cookie yet).</li>
 * </ul>
 * This layers on top of the {@code SameSite=Strict} cookie for defence in depth.
 */
public class CsrfHeaderFilter extends OncePerRequestFilter {

    private static final String CSRF_HEADER = "X-STC-CSRF";
    private static final String AUTH_COOKIE = "stcsm_jwt";
    private static final Set<String> SAFE_METHODS = Set.of("GET", "HEAD", "OPTIONS", "TRACE");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        if (requiresCsrfToken(request) && request.getHeader(CSRF_HEADER) == null) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Missing CSRF header\"}");
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean requiresCsrfToken(HttpServletRequest request) {
        if (SAFE_METHODS.contains(request.getMethod().toUpperCase())) {
            return false;
        }
        String path = request.getRequestURI();
        if (path != null && (path.equals("/auth/login") || path.startsWith("/ws"))) {
            return false;
        }
        /**
         * Non-cookie authentication paths cannot be driven by a forged browser request.
         */
        if (request.getHeader("Authorization") != null || request.getHeader("X-STC-Signature") != null) {
            return false;
        }
        return hasAuthCookie(request);
    }

    private boolean hasAuthCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return false;
        }
        for (Cookie cookie : cookies) {
            if (AUTH_COOKIE.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                return true;
            }
        }
        return false;
    }
}