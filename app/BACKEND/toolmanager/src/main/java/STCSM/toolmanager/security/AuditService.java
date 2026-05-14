package STCSM.toolmanager.security;

import STCSM.toolmanager.model.SecurityAuditLog;
import STCSM.toolmanager.repository.SecurityAuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuditService {

    private final SecurityAuditLogRepository repository;

    public AuditService(SecurityAuditLogRepository repository) {
        this.repository = repository;
    }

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
