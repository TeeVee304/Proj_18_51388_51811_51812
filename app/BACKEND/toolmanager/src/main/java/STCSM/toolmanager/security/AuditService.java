package STCSM.toolmanager.security;

import STCSM.toolmanager.model.SecurityAuditLog;
import STCSM.toolmanager.repository.SecurityAuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;


/**
 * Service responsible for recording security-related audit logs.
 */
@Service
public class AuditService {

    private final SecurityAuditLogRepository repository;

    
    /**
     * Constructs the AuditService.
     *
     * @param repository the repository for persisting security audit logs
     */
    public AuditService(SecurityAuditLogRepository repository) {
        this.repository = repository;
    }

    
    /**
     * Logs a security action into the audit trail.
     *
     * @param actor the entity performing the action
     * @param action the action performed
     * @param resource the resource affected
     * @param status the outcome status of the action
     * @param details additional details about the action
     * @param request the HTTP request context for extracting IP address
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
