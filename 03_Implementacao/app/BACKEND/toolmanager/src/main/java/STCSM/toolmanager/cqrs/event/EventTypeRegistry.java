package STCSM.toolmanager.cqrs.event;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Registry component responsible for maintaining the mapping between event type names
 * and their corresponding domain event payload classes.
 */
@Component
public class EventTypeRegistry {

    private final Map<String, Class<? extends DomainEventPayload>> byName = new HashMap<>();

    /**
     * Constructs a new EventTypeRegistry and registers all known domain event payload types.
     */
    public EventTypeRegistry() {
        register(ToolRegisteredEvent.class);
        register(ToolWithdrawnEvent.class);
        register(ToolReturnedEvent.class);
        register(ToolStatusForcedEvent.class);
    }

    /**
     * Registers a single event payload type by its simple class name.
     *
     * @param type the class representing the domain event payload
     */
    private void register(Class<? extends DomainEventPayload> type) {
        byName.put(type.getSimpleName(), type);
    }

    /**
     * Resolves an event type name to its corresponding class.
     *
     * @param eventType the name of the event type
     * @return the corresponding domain event payload class, or null if unknown
     */
    public Class<? extends DomainEventPayload> resolveOrNull(String eventType) {
        return byName.get(eventType);
    }
}
