package STCSM.toolmanager.cqrs.event;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Maps the {@code eventType} string persisted in {@code domain_event} to the
 * concrete {@link DomainEventPayload} class, so events can be deserialized when
 * replaying an aggregate's history or rebuilding a projection.
 * <p>
 * The persisted type discriminator is the event's simple class name (e.g.
 * {@code "ToolWithdrawnEvent"}), matching how {@code EventSourcedToolRepository}
 * writes it. New event types must be registered here.
 */
@Component
public class EventTypeRegistry {

    private final Map<String, Class<? extends DomainEventPayload>> byName = new HashMap<>();

    /** Registers all known event types. */
    public EventTypeRegistry() {
        register(ToolRegisteredEvent.class);
        register(ToolWithdrawnEvent.class);
        register(ToolReturnedEvent.class);
    }

    private void register(Class<? extends DomainEventPayload> type) {
        byName.put(type.getSimpleName(), type);
    }

    /**
     * Resolves an event type name to its class, or {@code null} if unknown.
     * Returning null lets the rebuild process safely skip event types that do
     * not belong to a rebuildable aggregate.
     *
     * @param eventType The persisted event type discriminator.
     * @return The matching class, or {@code null} if not registered.
     */
    public Class<? extends DomainEventPayload> resolveOrNull(String eventType) {
        return byName.get(eventType);
    }
}
