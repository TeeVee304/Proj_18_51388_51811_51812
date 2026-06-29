package STCSM.toolmanager.cqrs.projection;

/**
 * Applies a single logged event to a read model. Implementations must be
 * <b>idempotent</b>: the runtime guarantees at-least-once delivery, so applying
 * the same event twice must not corrupt the projection.
 * <p>
 * Implementations should throw a {@link RuntimeException} on a non-recoverable
 * apply error; the runtime rolls back, retries, and eventually dead-letters.
 */
@FunctionalInterface
public interface EventHandler {

    /**
     * @param eventType Type discriminator of the event.
     * @param payload   JSON payload of the event.
     */
    void handle(String eventType, String payload);
}
