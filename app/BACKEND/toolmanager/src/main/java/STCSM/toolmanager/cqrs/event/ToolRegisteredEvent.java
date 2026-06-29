package STCSM.toolmanager.cqrs.event;

import java.time.LocalDateTime;

/**
 * Genesis event of a tool's event stream.
 * <p>
 * Recorded when a tool first enters the system (version 1). Without a genesis
 * fact in the Event Store, a from-zero projection rebuild could not reconstruct
 * a tool that was created but never withdrawn. It carries the immutable identity
 * and the initial state so the read model can be rebuilt purely from the stream.
 *
 * @param toolId        Unique identifier of the tool.
 * @param description   Human-readable description at registration time.
 * @param initialStatus Initial {@code Tool.ToolStatus} name (typically IN_CABINET).
 * @param timestamp     Moment the tool was registered.
 */
public record ToolRegisteredEvent(
        String toolId,
        String description,
        String initialStatus,
        LocalDateTime timestamp
) implements DomainEventPayload {

    @Override
    public String aggregateId() {
        return toolId;
    }

    @Override
    public LocalDateTime occurredAt() {
        return timestamp;
    }
}
