package STCSM.toolmanager.cqrs.aggregate;

import STCSM.toolmanager.cqrs.event.DomainEventPayload;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.cqrs.event.ToolReturnedEvent;
import STCSM.toolmanager.cqrs.event.ToolStatusForcedEvent;
import STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent;
import STCSM.toolmanager.model.Tool.ToolStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Represents the Tool Aggregate in the domain, enforcing business invariants and computing state
 * changes based on applied domain events.
 */
public class ToolAggregate {

    private final String id;
    private boolean registered;
    private ToolStatus status;
    private String holderEmployeeId;
    private long version;

    /**
     * Constructs a new ToolAggregate with the specified identifier.
     *
     * @param id the unique identifier of the tool
     */
    private ToolAggregate(String id) {
        this.id = id;
    }

    /**
     * Rehydrates a ToolAggregate by applying a chronological stream of past events.
     *
     * @param id     the unique identifier of the tool
     * @param stream the sequence of versioned events to apply
     * @return the fully reconstructed ToolAggregate
     */
    public static ToolAggregate rehydrate(String id, List<? extends VersionedEvent> stream) {
        ToolAggregate agg = new ToolAggregate(id);
        for (VersionedEvent ve : stream) {
            agg.apply(ve.payload());
            agg.version = ve.version();
        }
        return agg;
    }


    /**
     * Reconciles the presence of the tool inside a cabinet, determining if a return or withdrawal event
     * has occurred based on current state.
     *
     * @param cabinetId  the identifier of the cabinet
     * @param employeeId the identifier of the employee performing the action
     * @param present    true if the tool was detected as present, false otherwise
     * @param at         the timestamp of the detection
     * @return a list containing the resulting domain event, or an empty list if no change occurred
     */
    public List<DomainEventPayload> reconcilePresence(String cabinetId, String employeeId,
                                                      boolean present, LocalDateTime at) {
        requireRegistered();
        if (present) {
            if (status == ToolStatus.IN_CABINET) {
                return List.of(); 
            }
            return List.of(new ToolReturnedEvent(id, cabinetId, employeeId, at));
        } else {
            if (status == ToolStatus.IN_CABINET) {
                return List.of(new ToolWithdrawnEvent(id, cabinetId, employeeId, at));
            }
            return List.of(); 
        }
    }

    /**
     * Produces a status-override event when an administrator forces a tool's status directly,
     * bypassing the normal withdraw/return reconciliation (UC04 - Forcar Transicao de Estado).
     *
     * @param newStatus the status the administrator wants to force
     * @param adminId   the authenticated administrator performing the override
     * @param reason    justification for the override (kept for audit)
     * @param at        the timestamp of the override
     * @return a list containing the resulting domain event, or an empty list if the tool is
     *         already in the requested status (no-op)
     */
    public List<DomainEventPayload> forceStatus(ToolStatus newStatus, String adminId, String reason, LocalDateTime at) {
        requireRegistered();
        if (this.status == newStatus) {
            return List.of();
        }
        return List.of(new ToolStatusForcedEvent(id, newStatus.name(), adminId, reason, at));
    }

    /**
     * Applies a domain event to mutate the internal state of the aggregate.
     *
     * @param event the domain event payload to apply
     */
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
        } else if (event instanceof ToolStatusForcedEvent e) {
            this.status = ToolStatus.valueOf(e.newStatus());
            if (this.status != ToolStatus.IN_USE) {
                this.holderEmployeeId = null;
            }
        }

    }

    /**
     * Enforces that the aggregate has a genesis event applied.
     *
     * @throws IllegalStateException if the aggregate is not registered
     */
    private void requireRegistered() {
        if (!registered) {
            throw new IllegalStateException("Tool " + id + " has no genesis event; cannot decide commands");
        }
    }

    /**
     * Retrieves the aggregate identifier.
     *
     * @return the aggregate identifier
     */
    public String getId() {
        return id;
    }

    /**
     * Checks whether the aggregate has been initialized.
     *
     * @return true if registered, false otherwise
     */
    public boolean isRegistered() {
        return registered;
    }

    /**
     * Retrieves the current status of the tool.
     *
     * @return the tool status
     */
    public ToolStatus getStatus() {
        return status;
    }

    /**
     * Retrieves the identifier of the employee currently holding the tool.
     *
     * @return the employee identifier, or null if the tool is not in use
     */
    public String getHolderEmployeeId() {
        return holderEmployeeId;
    }

    /**
     * Retrieves the current version of the aggregate.
     *
     * @return the current version
     */
    public long getVersion() {
        return version;
    }

    /**
     * Represents a domain event combined with its sequence version in the aggregate's event stream.
     */
    public interface VersionedEvent {
        DomainEventPayload payload();

        long version();
    }
}
