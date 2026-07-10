package STCSM.toolmanager.controller;

import STCSM.toolmanager.dto.ChangePasswordRequest;
import STCSM.toolmanager.security.JwtService;
import STCSM.toolmanager.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.Map;

/**
 * Self-service account operations for the currently authenticated employee.
 */
@RestController
@RequestMapping("/account")
public class AccountController {

    private final EmployeeService employeeService;
    private final JwtService jwtService;
    private final boolean cookieSecure;
    private final String cookieSameSite;

    public AccountController(EmployeeService employeeService, JwtService jwtService,
                            @Value("${stcsm.security.cookie-secure:true}") boolean cookieSecure,
                            @Value("${stcsm.security.cookie-same-site:Lax}") String cookieSameSite) {
        this.employeeService = employeeService;
        this.jwtService = jwtService;
        this.cookieSecure = cookieSecure;
        this.cookieSameSite = cookieSameSite;
    }

    /**
     * Lets the authenticated employee replace their own password. On success the
     * "must change password" flag is cleared and a fresh token (without the
     * password-reset restriction) is issued so the caller regains full access.
     *
     * @param request the current and new password
     * @return 200 with a refreshed auth cookie, or 400 if the request is rejected
     */
    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Not authenticated"));
        }
        String username = auth.getName();

        try {
            employeeService.changeOwnPassword(username, request.currentPassword(), request.newPassword());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }

        /**
         * Mint a clean token (no pwd_reset claim) so the account is unblocked.
         */
        String token = jwtService.generateToken(username);
        ResponseCookie cookie = ResponseCookie.from("stcsm_jwt", token)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(cookieSameSite)
                .path("/")
                .maxAge(Duration.ofHours(8))
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(Map.of("message", "Password changed successfully."));
    }
}