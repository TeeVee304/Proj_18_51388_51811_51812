package STCSM.toolmanager.cqrs.event;

import java.time.LocalDateTime;

/**
 * Base interface for all domain events, representing a state change that has occurred in the system.
 */
public interface DomainEventPayload {

    /**
     * Retrieves the identifier of the aggregate this event belongs to.
     *
     * @return the aggregate identifier
     */
    String aggregateId();

    /**
     * Retrieves the timestamp when this event occurred.
     *
     * @return the event occurrence timestamp
     */
    LocalDateTime occurredAt();
}
