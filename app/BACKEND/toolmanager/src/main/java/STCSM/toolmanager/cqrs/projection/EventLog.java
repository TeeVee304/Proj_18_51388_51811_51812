package STCSM.toolmanager.cqrs.projection;

import java.util.Optional;

/**
 * Abstraction over an append-only, globally-ordered event log that a
 * checkpointed subscriber can stream.
 * <p>
 * Both the operational Event Store ({@code domain_event}) and the audit outbox
 * ({@code outbox_event}) implement this, so a single projection runtime can
 * drive every read model.
 */
public interface EventLog {

    /**
     * Returns the next event strictly after the given global id, if any.
     *
     * @param afterId The last applied global id (0 to start from the beginning).
     * @return The next event in id order, or empty if the log is caught up.
     */
    Optional<LoggedEvent> findFirstAfter(long afterId);

    /**
     * @return the highest global id currently in the log (0 if empty).
     */
    long maxId();

    /**
     * Minimal, storage-agnostic view of a persisted event.
     *
     * @param id        Global, monotonically increasing log id.
     * @param eventType Type discriminator used to deserialize the payload.
     * @param payload   JSON payload.
     */
    record LoggedEvent(long id, String eventType, String payload) {}
}
