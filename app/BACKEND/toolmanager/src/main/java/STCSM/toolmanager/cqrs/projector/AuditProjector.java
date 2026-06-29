package STCSM.toolmanager.cqrs.projector;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.model.AuditLog;
import STCSM.toolmanager.repository.AuditLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Projector that persists administrative actions as immutable {@code audit_log}
 * records.
 * <p>
 * Driven by the checkpointed {@code AuditProjectionDispatcher}, which relays
 * events from the transactional outbox. The apply method runs inside the
 * dispatcher's per-event transaction, so it is not annotated {@code @Transactional}
 * itself.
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
     * Persists an administrative action to the audit log. Idempotent enough for
     * replay: the audit log is an append-only record of facts.
     *
     * @param event The admin action event to be audited.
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
