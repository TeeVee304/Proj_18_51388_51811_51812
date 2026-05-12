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
 * Projector assíncrono responsável por persistir AdminActionEvents
 * como registos imutáveis no audit_log.
 *
 * Espelha o padrão do Projector operacional, mas para o domínio administrativo.
 */
@Service
public class AuditEventListener {

    private static final Logger log = LoggerFactory.getLogger(AuditEventListener.class);

    private final AuditLogRepository auditLogRepository;

    public AuditEventListener(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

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
