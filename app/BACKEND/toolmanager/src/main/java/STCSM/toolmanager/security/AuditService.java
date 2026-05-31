package STCSM.toolmanager.security;

import STCSM.toolmanager.model.SecurityAuditLog;
import STCSM.toolmanager.repository.SecurityAuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Service for logging security-related audit events.
 */
@Service
public class AuditService {

    private final SecurityAuditLogRepository repository;

    /**
     * Constructs the AuditService.
     *
     * @param repository The repository to store audit logs.
     */
    public AuditService(SecurityAuditLogRepository repository) {
        this.repository = repository;
    }

    /**
     * Logs a security audit event.
     *
     * @param actor The user or system performing the action.
     * @param action The action being performed.
     * @param resource The resource being accessed or modified.
     * @param status The outcome of the action (e.g., SUCCESS, FAILURE).
     * @param details Additional context or details about the event.
     * @param request The HTTP request associated with the event.
     */
    public void log(String actor, String action, String resource, String status, String details, HttpServletRequest request) {
        SecurityAuditLog entry = SecurityAuditLog.builder()
                .timestamp(LocalDateTime.now())
                .actor(actor)
                .action(action)
                .resource(resource)
                .status(status)
                .details(details)
                .ipAddress(request != null ? request.getRemoteAddr() : "system")
                .build();
        
        repository.save(entry);
    }
}
