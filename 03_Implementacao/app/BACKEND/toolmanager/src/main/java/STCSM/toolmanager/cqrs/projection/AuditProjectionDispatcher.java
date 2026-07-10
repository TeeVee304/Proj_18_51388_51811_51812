package STCSM.toolmanager.cqrs.projection;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Dispatcher responsible for scheduling and draining the outbox event log
 * for the audit projection on a regular interval.
 */
@Component
public class AuditProjectionDispatcher {

    /**
     * The name of the audit projection checkpoint.
     */
    public static final String PROJECTION = "audit";

    private static final int MAX_BATCH = 500;

    private final ProjectionRunner runner;
    private final OutboxEventLog outboxEventLog;
    private final AuditEventDispatcher auditEventDispatcher;

    /**
     * Constructs a new AuditProjectionDispatcher.
     *
     * @param runner               the projection runner for executing batches
     * @param outboxEventLog       the event log source for audit events
     * @param auditEventDispatcher the handler for dispatching individual audit events
     */
    public AuditProjectionDispatcher(ProjectionRunner runner,
                                     OutboxEventLog outboxEventLog,
                                     AuditEventDispatcher auditEventDispatcher) {
        this.runner = runner;
        this.outboxEventLog = outboxEventLog;
        this.auditEventDispatcher = auditEventDispatcher;
    }

    /**
     * Periodically polls the outbox event log and drains a batch of events to the dispatcher.
     */
    @Scheduled(fixedDelayString = "${projection.audit.poll-ms:500}")
    public void poll() {
        runner.drain(PROJECTION, outboxEventLog, auditEventDispatcher, MAX_BATCH);
    }
}
