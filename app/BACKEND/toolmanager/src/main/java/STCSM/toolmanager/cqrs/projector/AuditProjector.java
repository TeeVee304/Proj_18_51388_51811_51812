package STCSM.toolmanager.cqrs.projector;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.model.AuditLog;
import STCSM.toolmanager.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Asynchronous projector responsible for persisting AdminActionEvents
 * as immutable records in the audit_log.
 *
 * Mirrors the operational Projector pattern, but for the administrative domain.
 */
@Service
public class AuditProjector {

    private static final Logger log = LoggerFactory.getLogger(AuditProjector.class);

    private final AuditLogRepository auditLogRepository;

    /**
     * Constructs the AuditProjector.
     *
     * @param auditLogRepository Repository for saving audit logs.
     */
    public AuditProjector(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * Handles the AdminActionEvent asynchronously to save audit logs.
     *
     * @param event The admin action event to be audited.
     */
    @Async
    @EventListener
    @Transactional
    public void on(AdminActionEvent event) {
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
