package STCSM.toolmanager.cqrs.event;

import java.time.LocalDateTime;

/**
 * Domain event signaling the withdrawal of a tool from the cabinet.
 *
 * @param toolId     Unique identifier of the withdrawn tool.
 * @param cabinetId  Identifier of the cabinet from which the tool was extracted.
 * @param employeeId Identifier of the technician or admin responsible for the withdrawal.
 * @param timestamp  Exact moment when the withdrawal action was registered in the cabinet.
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
