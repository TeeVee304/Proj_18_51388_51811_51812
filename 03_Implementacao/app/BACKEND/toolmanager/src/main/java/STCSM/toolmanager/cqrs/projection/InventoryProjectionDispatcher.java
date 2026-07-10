package STCSM.toolmanager.cqrs.projection;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Dispatcher responsible for scheduling and draining the domain event log
 * for the inventory projection on a regular interval.
 */
@Component
public class InventoryProjectionDispatcher {

    /**
     * The name of the inventory projection checkpoint.
     */
    public static final String PROJECTION = "inventory";

    private static final int MAX_BATCH = 500;

    private final ProjectionRunner runner;
    private final DomainEventLog domainEventLog;
    private final ToolEventDispatcher toolEventDispatcher;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Constructs a new InventoryProjectionDispatcher.
     *
     * @param runner              the projection runner for executing batches
     * @param domainEventLog      the event log source for domain events
     * @param toolEventDispatcher the handler for dispatching individual tool events
     * @param messagingTemplate   the messaging template for WebSocket notifications
     */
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
     * Periodically polls the domain event log and drains a batch of events to the dispatcher.
     * Triggers a WebSocket notification if events were applied.
     */
    @Scheduled(fixedDelayString = "${projection.inventory.poll-ms:250}")
    public void poll() {
        boolean applied = runner.drain(PROJECTION, domainEventLog, toolEventDispatcher, MAX_BATCH);
        if (applied) {
            messagingTemplate.convertAndSend("/topic/updates", "INVENTORY_UPDATED");
        }
    }
}
