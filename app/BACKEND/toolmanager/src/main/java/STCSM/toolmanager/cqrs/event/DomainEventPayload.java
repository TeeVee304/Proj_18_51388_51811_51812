package STCSM.toolmanager.cqrs.event;

import java.time.LocalDateTime;

/**
 * Marker interface implemented by every event that is appended to the operational
 * Event Store and that participates in aggregate rehydration.
 * <p>
 * It exposes the two pieces of metadata the Event Sourcing machinery needs in a
 * type-agnostic way: which aggregate the event belongs to, and when it occurred.
 * The concrete event {@code record} types carry the domain-specific payload.
 * <p>
 * Note: {@code AdminActionEvent} intentionally does <b>not</b> implement this
 * interface — it is a transient Spring application event used for the audit log,
 * not a persisted, replayable domain fact.
 */
public interface DomainEventPayload {

    /**
     * @return the identifier of the aggregate this event mutates
     *         (for the tool lifecycle this is the tool id).
     */
    String aggregateId();

    /**
     * @return the exact moment the domain fact occurred.
     */
    LocalDateTime occurredAt();
}
