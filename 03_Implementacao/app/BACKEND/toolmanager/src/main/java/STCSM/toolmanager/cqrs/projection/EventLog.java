package STCSM.toolmanager.cqrs.projection;

import java.util.Optional;

/**
 * Interface defining a readable log of domain events for projection consumption.
 */
public interface EventLog {

    /**
     * Retrieves the first logged event that occurred after the given event ID.
     *
     * @param afterId the ID after which to search
     * @return an optional containing the next event, or empty if none exist
     */
    Optional<LoggedEvent> findFirstAfter(long afterId);

    /**
     * Retrieves the maximum event ID currently present in the log.
     *
     * @return the highest event ID, or 0 if empty
     */
    long maxId();

    /**
     * Represents a serialized event loaded from the log.
     *
     * @param id        the unique sequential ID of the event
     * @param eventType the type name of the event
     * @param payload   the JSON serialized payload
     */
    record LoggedEvent(long id, String eventType, String payload) {}
}
