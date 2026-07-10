package STCSM.toolmanager.cqrs.event;

import java.time.LocalDateTime;

/**
 * Domain event representing an administrator directly overriding a tool's status,
 * bypassing the normal withdraw/return reconciliation flow.
 *
 * Covers UC04 (Forcar Transicao de Estado): cases the physical withdraw/return flow at a
 * cabinet cannot express, e.g. an administrator confirming a tool is truly lost (MISSING),
 * or manually correcting a read-model divergence. Unlike ToolWithdrawnEvent/ToolReturnedEvent,
 * this event is never produced automatically - it is always the result of an explicit,
 * authenticated ADMIN action, which is why it carries both the acting admin and a mandatory
 * reason for audit purposes.
 */
public record ToolStatusForcedEvent(
        String toolId,
        String newStatus,  /** Tool.ToolStatus enum name as string */
        String adminId,    /** authenticated principal who performed the override */
        String reason,     /** justification, kept for audit trail */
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