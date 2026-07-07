package STCSM.toolmanager.cqrs.projection;

import STCSM.toolmanager.cqrs.event.DomainEventPayload;
import STCSM.toolmanager.cqrs.event.EventTypeRegistry;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.cqrs.event.ToolReturnedEvent;
import STCSM.toolmanager.cqrs.event.ToolStatusForcedEvent;
import STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent;
import STCSM.toolmanager.cqrs.projector.InventoryProjector;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

/**
 * Dispatcher responsible for deserializing tool domain events and delegating
 * them to the InventoryProjector for read model updates.
 */
@Component
public class ToolEventDispatcher implements EventHandler {

    private final EventTypeRegistry eventTypeRegistry;
    private final ObjectMapper objectMapper;
    private final InventoryProjector inventoryProjector;

    /**
     * Constructs a new ToolEventDispatcher.
     *
     * @param eventTypeRegistry  the registry for mapping event types
     * @param objectMapper       the mapper for JSON deserialization
     * @param inventoryProjector the projector that updates inventory read models
     */
    public ToolEventDispatcher(EventTypeRegistry eventTypeRegistry,
                               ObjectMapper objectMapper,
                               InventoryProjector inventoryProjector) {
        this.eventTypeRegistry = eventTypeRegistry;
        this.objectMapper = objectMapper;
        this.inventoryProjector = inventoryProjector;
    }

    /**
     * Handles an incoming event by resolving its type, deserializing its payload,
     * and delegating to the appropriate projector method.
     *
     * @param eventType the type name of the event
     * @param payload   the serialized JSON payload of the event
     */
    @Override
    public void handle(String eventType, String payload) {
        Class<? extends DomainEventPayload> type = eventTypeRegistry.resolveOrNull(eventType);
        if (type == null) {
            return; 
        }
        DomainEventPayload event = deserialize(payload, type);

        if (event instanceof ToolRegisteredEvent e) {
            inventoryProjector.applyRegistered(e);
        } else if (event instanceof ToolWithdrawnEvent e) {
            inventoryProjector.applyWithdrawn(e);
        } else if (event instanceof ToolReturnedEvent e) {
            inventoryProjector.applyReturned(e);
        } else if (event instanceof ToolStatusForcedEvent e) {
            inventoryProjector.applyForced(e);
        }
    }

    /**
     * Deserializes a JSON payload into a specific domain event payload type.
     *
     * @param payload the JSON payload to deserialize
     * @param type    the expected class of the domain event
     * @return the deserialized domain event payload
     * @throws IllegalStateException if deserialization fails
     */
    private DomainEventPayload deserialize(String payload, Class<? extends DomainEventPayload> type) {
        try {
            return objectMapper.readValue(payload, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to deserialize " + type.getSimpleName(), e);
        }
    }
}
