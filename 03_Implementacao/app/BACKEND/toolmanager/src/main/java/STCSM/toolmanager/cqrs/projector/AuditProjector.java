package STCSM.toolmanager.cqrs.projector;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.model.AuditLog;
import STCSM.toolmanager.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Projector responsible for updating the audit read model based on administrative domain events.
 */
@Service
public class AuditProjector {

    private static final Logger log = LoggerFactory.getLogger(AuditProjector.class);

    private final AuditLogRepository auditLogRepository;

    /**
     * Constructs a new AuditProjector.
     *
     * @param auditLogRepository the repository for persisting audit logs
     */
    public AuditProjector(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * Applies an AdminActionEvent by creating and persisting a new audit log entry.
     *
     * @param event the domain event containing admin action details
     */
    public void applyAdminAction(AdminActionEvent event) {
        log.info("Auditing admin action: {} on {} [{}]",
                event.actionType(), event.entityType(), event.entityId());

        AuditLog entry = new AuditLog(
                event.actionType(),
                event.entityType(),
                event.entityId(),
                event.payload(),
                event.performedBy(),
                LocalDateTime.now()
        );

        auditLogRepository.save(entry);
    }
}
