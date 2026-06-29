package STCSM.toolmanager.cqrs.projection;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Live, checkpointed subscriber that relays the transactional outbox into the
 * audit read model. Replaces the previous {@code @Async @EventListener} on
 * {@code AuditProjector}.
 */
@Component
public class AuditProjectionDispatcher {

    /** Projection (checkpoint) name. */
    public static final String PROJECTION = "audit";

    private static final int MAX_BATCH = 500;

    private final ProjectionRunner runner;
    private final OutboxEventLog outboxEventLog;
    private final AuditEventDispatcher auditEventDispatcher;

    public AuditProjectionDispatcher(ProjectionRunner runner,
                                     OutboxEventLog outboxEventLog,
                                     AuditEventDispatcher auditEventDispatcher) {
        this.runner = runner;
        this.outboxEventLog = outboxEventLog;
        this.auditEventDispatcher = auditEventDispatcher;
    }

    /** Polls the outbox and projects new admin actions to the audit log. */
    @Scheduled(fixedDelayString = "${projection.audit.poll-ms:500}")
    public void poll() {
        runner.drain(PROJECTION, outboxEventLog, auditEventDispatcher, MAX_BATCH);
    }
}
