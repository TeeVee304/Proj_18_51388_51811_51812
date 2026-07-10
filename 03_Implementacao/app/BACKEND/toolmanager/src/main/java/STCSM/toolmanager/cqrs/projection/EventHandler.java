package STCSM.toolmanager.cqrs.projection;

/**
 * Functional interface for handling an individual domain event payload.
 */
@FunctionalInterface
public interface EventHandler {

    /**
     * Handles a single domain event.
     *
     * @param eventType the type name of the event
     * @param payload   the serialized JSON payload of the event
     */
    void handle(String eventType, String payload);
}
