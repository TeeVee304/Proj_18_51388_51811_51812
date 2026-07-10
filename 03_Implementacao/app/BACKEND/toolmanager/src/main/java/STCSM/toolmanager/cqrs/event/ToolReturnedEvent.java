package STCSM.toolmanager.cqrs.event;

import java.time.LocalDateTime;

/**
 * Domain event representing a tool being returned to a cabinet.
 *
 * @param toolId     the unique identifier of the tool
 * @param cabinetId  the identifier of the cabinet receiving the tool
 * @param employeeId the identifier of the employee returning the tool
 * @param timestamp  the exact time when the tool was returned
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
