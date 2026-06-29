package STCSM.toolmanager.cqrs.projection;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Live, checkpointed subscriber that projects the operational Event Store into
 * the inventory read model.
 * <p>
 * Replaces the previous fire-and-forget {@code @Async @EventListener}: it reads
 * only committed events, in order, advancing a durable checkpoint in the same
 * transaction as each apply. A single WebSocket signal is emitted only after the
 * batch commits, so the dashboard is told to refresh once the read model is
 * actually current (correct RNF06 semantics).
 */
@Component
public class InventoryProjectionDispatcher {

    /** Projection (checkpoint) name. */
    public static final String PROJECTION = "inventory";

    private static final int MAX_BATCH = 500;

    private final ProjectionRunner runner;
    private final DomainEventLog domainEventLog;
    private final ToolEventDispatcher toolEventDispatcher;
    private final SimpMessagingTemplate messagingTemplate;

    public InventoryProjectionDispatcher(ProjectionRunner runner,
                                         DomainEventLog domainEventLog,
                                         ToolEventDispatcher toolEventDispatcher,
                                         SimpMessagingTemplate messagingTemplate) {
        this.runner = runner;
        this.domainEventLog = domainEventLog;
        this.toolEventDispatcher = toolEventDispatcher;
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Polls the Event Store and projects any new tool events. The short fixed
     * delay (default 250ms) keeps propagation well under the 2s RNF06 budget.
     */
    @Scheduled(fixedDelayString = "${projection.inventory.poll-ms:250}")
    public void poll() {
        boolean applied = runner.drain(PROJECTION, domainEventLog, toolEventDispatcher, MAX_BATCH);
        if (applied) {
            messagingTemplate.convertAndSend("/topic/updates", "INVENTORY_UPDATED");
        }
    }
}
