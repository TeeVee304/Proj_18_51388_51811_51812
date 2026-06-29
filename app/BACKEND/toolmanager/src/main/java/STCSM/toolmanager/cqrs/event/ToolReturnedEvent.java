package STCSM.toolmanager.cqrs.event;

import java.time.LocalDateTime;

/**
 * Event representing the return of a tool to a cabinet.
 */
public record ToolReturnedEvent(
        String toolId,
        String cabinetId,
        String employeeId,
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
