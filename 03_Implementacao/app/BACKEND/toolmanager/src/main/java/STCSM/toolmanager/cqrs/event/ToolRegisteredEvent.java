package STCSM.toolmanager.cqrs.event;

import java.time.LocalDateTime;

/**
 * Domain event representing the initial registration of a tool in the system.
 *
 * @param toolId        the unique identifier of the registered tool
 * @param description   the description of the tool
 * @param initialStatus the initial status of the tool
 * @param timestamp     the exact time when the tool was registered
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
