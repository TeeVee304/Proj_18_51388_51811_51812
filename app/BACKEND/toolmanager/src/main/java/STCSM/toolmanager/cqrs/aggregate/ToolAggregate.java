package STCSM.toolmanager.cqrs.aggregate;

import STCSM.toolmanager.cqrs.event.DomainEventPayload;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.cqrs.event.ToolReturnedEvent;
import STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent;
import STCSM.toolmanager.model.Tool.ToolStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Event-sourced write-model of a single tool.
 * <p>
 * This is a pure, in-memory state machine with no JPA or Spring dependencies.
 * Its state is reconstructed by replaying the tool's event stream
 * ({@link #rehydrate}), and command methods decide whether new events are
 * warranted based on that reconstructed state — never by reading the SQL read
 * model. This is what makes the Event Store the source of truth rather than a
 * parallel audit log.
 * <p>
 * Decision methods do not mutate the aggregate; they return the resulting
 * events. The {@code EventSourcedToolRepository} is responsible for appending
 * those events with the expected version. Apply methods are the only mutators
 * and contain no validation, so they are safe to use for replay.
 */
public class ToolAggregate {

    private final String id;
    private boolean registered;
    private ToolStatus status;
    private String holderEmployeeId;
    private long version;

    private ToolAggregate(String id) {
        this.id = id;
    }

    /**
     * Reconstructs a tool aggregate by applying its event stream in version order.
     *
     * @param id     The tool (aggregate) id.
     * @param stream The events for this aggregate, already ordered by version.
     * @return The rehydrated aggregate (not yet registered if the stream is empty).
     */
    public static ToolAggregate rehydrate(String id, List<? extends VersionedEvent> stream) {
        ToolAggregate agg = new ToolAggregate(id);
        for (VersionedEvent ve : stream) {
            agg.apply(ve.payload());
            agg.version = ve.version();
        }
        return agg;
    }

    // ---------------------------------------------------------------------
    // Command (decision) methods — validate invariants, return events.
    // ---------------------------------------------------------------------

    /**
     * Reconciles the tool against its observed physical presence when a cabinet
     * closes, returning at most one transition event.
     * <p>
     * The decision is made on the rehydrated state, so redundant observations
     * (e.g. a tool reported absent while it is already "in use") produce no
     * event. This keeps the stream a faithful record of real transitions.
     *
     * @param cabinetId  Cabinet that emitted the close event.
     * @param employeeId Technician associated with the cycle.
     * @param present    Whether the tool was physically detected in the cabinet.
     * @param at         Timestamp of the cabinet-close cycle.
     * @return Zero or one event describing the resulting transition.
     */
    public List<DomainEventPayload> reconcilePresence(String cabinetId, String employeeId,
                                                      boolean present, LocalDateTime at) {
        requireRegistered();
        if (present) {
            if (status == ToolStatus.IN_CABINET) {
                return List.of(); // already accounted for
            }
            return List.of(new ToolReturnedEvent(id, cabinetId, employeeId, at));
        } else {
            if (status == ToolStatus.IN_CABINET) {
                return List.of(new ToolWithdrawnEvent(id, cabinetId, employeeId, at));
            }
            return List.of(); // already out (or missing); not a new transition
        }
    }

    // ---------------------------------------------------------------------
    // Apply methods — the only state mutators. No validation (replay-safe).
    // ---------------------------------------------------------------------

    private void apply(DomainEventPayload event) {
        if (event instanceof ToolRegisteredEvent e) {
            this.registered = true;
            this.status = ToolStatus.valueOf(e.initialStatus());
            this.holderEmployeeId = null;
        } else if (event instanceof ToolWithdrawnEvent e) {
            this.status = ToolStatus.IN_USE;
            this.holderEmployeeId = e.employeeId();
        } else if (event instanceof ToolReturnedEvent e) {
            this.status = ToolStatus.IN_CABINET;
            this.holderEmployeeId = null;
        }
        // Unknown event types are ignored on the write model.
    }

    private void requireRegistered() {
        if (!registered) {
            throw new IllegalStateException("Tool " + id + " has no genesis event; cannot decide commands");
        }
    }

    // ---------------------------------------------------------------------
    // Accessors
    // ---------------------------------------------------------------------

    public String getId() {
        return id;
    }

    public boolean isRegistered() {
        return registered;
    }

    public ToolStatus getStatus() {
        return status;
    }

    public String getHolderEmployeeId() {
        return holderEmployeeId;
    }

    /** @return version of the last applied event (0 if the stream was empty). */
    public long getVersion() {
        return version;
    }

    /**
     * Lightweight pairing of an event payload with its persisted aggregate
     * version, used to feed {@link #rehydrate} without coupling the aggregate
     * to the JPA entity.
     */
    public interface VersionedEvent {
        DomainEventPayload payload();

        long version();
    }
}
