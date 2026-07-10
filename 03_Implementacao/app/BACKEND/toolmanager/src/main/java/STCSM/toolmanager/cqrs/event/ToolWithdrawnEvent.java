package STCSM.toolmanager.cqrs.event;

import java.time.LocalDateTime;

/**
 * Domain event representing a tool being withdrawn from a cabinet.
 *
 * @param toolId     the unique identifier of the tool
 * @param cabinetId  the identifier of the cabinet dispensing the tool
 * @param employeeId the identifier of the employee withdrawing the tool
 * @param timestamp  the exact time when the tool was withdrawn
 */
public record ToolWithdrawnEvent(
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
