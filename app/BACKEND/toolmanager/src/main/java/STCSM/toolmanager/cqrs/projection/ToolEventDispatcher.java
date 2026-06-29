package STCSM.toolmanager.cqrs.projection;

import STCSM.toolmanager.cqrs.event.DomainEventPayload;
import STCSM.toolmanager.cqrs.event.EventTypeRegistry;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.cqrs.event.ToolReturnedEvent;
import STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent;
import STCSM.toolmanager.cqrs.projector.InventoryProjector;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

/**
 * {@link EventHandler} that applies tool domain events to the inventory read
 * model. This single dispatch path is shared by the live checkpointed
 * subscriber ({@code InventoryProjectionDispatcher}) and the full
 * {@code ProjectionRebuildService}, so a rebuilt read model is guaranteed
 * identical to the live-projected one.
 */
@Component
public class ToolEventDispatcher implements EventHandler {

    private final EventTypeRegistry eventTypeRegistry;
    private final ObjectMapper objectMapper;
    private final InventoryProjector inventoryProjector;

    public ToolEventDispatcher(EventTypeRegistry eventTypeRegistry,
                               ObjectMapper objectMapper,
                               InventoryProjector inventoryProjector) {
        this.eventTypeRegistry = eventTypeRegistry;
        this.objectMapper = objectMapper;
        this.inventoryProjector = inventoryProjector;
    }

    @Override
    public void handle(String eventType, String payload) {
        Class<? extends DomainEventPayload> type = eventTypeRegistry.resolveOrNull(eventType);
        if (type == null) {
            return; // not a tool-aggregate event; skip
        }
        DomainEventPayload event = deserialize(payload, type);

        if (event instanceof ToolRegisteredEvent e) {
            inventoryProjector.applyRegistered(e);
        } else if (event instanceof ToolWithdrawnEvent e) {
            inventoryProjector.applyWithdrawn(e);
        } else if (event instanceof ToolReturnedEvent e) {
            inventoryProjector.applyReturned(e);
        }
    }

    private DomainEventPayload deserialize(String payload, Class<? extends DomainEventPayload> type) {
        try {
            return objectMapper.readValue(payload, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize " + type.getSimpleName(), e);
        }
    }
}
