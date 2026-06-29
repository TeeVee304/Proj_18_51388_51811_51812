package STCSM.toolmanager.cqrs.handler;

import STCSM.toolmanager.cqrs.aggregate.EventSourcedToolRepository;
import STCSM.toolmanager.cqrs.aggregate.ToolAggregate;
import STCSM.toolmanager.cqrs.event.DomainEventPayload;
import STCSM.toolmanager.dto.CabinetCloseEventDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Applies a single tool's cabinet-close transition in its own transaction.
 * <p>
 * Kept as a separate bean so the {@code @Transactional} boundary is per tool
 * (a real proxy boundary, not self-invocation). This is what lets the
 * orchestrator retry a single tool on a version conflict without poisoning the
 * other tools in the same command — the previous single command-wide
 * transaction made catch-and-continue impossible (a collision marked the whole
 * transaction rollback-only).
 */
@Service
public class ToolCommandExecutor {

    private static final Logger log = LoggerFactory.getLogger(ToolCommandExecutor.class);

    private final EventSourcedToolRepository toolAggregates;

    public ToolCommandExecutor(EventSourcedToolRepository toolAggregates) {
        this.toolAggregates = toolAggregates;
    }

    /** Result of applying one tool's transition. */
    public enum Outcome {
        /** A transition event was appended. */
        APPLIED,
        /** State already consistent; nothing to do. */
        NOOP,
        /** Tool has no event stream (unknown to the event-sourced model). */
        UNREGISTERED
    }

    /**
     * Rehydrates the tool, decides the transition, and appends the resulting
     * event(s) — all in one transaction.
     *
     * @param cabinetId  Cabinet that emitted the close.
     * @param employeeId Technician associated with the cycle.
     * @param toolStatus Observed presence of the tool.
     * @return The outcome of the attempt.
     * @throws STCSM.toolmanager.cqrs.aggregate.AggregateConcurrencyException
     *         if a concurrent writer advanced the stream first (rolls back; the
     *         caller is expected to retry on fresh state).
     */
    @Transactional
    public Outcome applyClose(String cabinetId, String employeeId, CabinetCloseEventDTO.ToolStatusDTO toolStatus) {
        String toolId = toolStatus.getToolId();

        ToolAggregate tool = toolAggregates.load(toolId);
        if (!tool.isRegistered()) {
            log.warn("Tool {} has no event stream; skipping cabinet-close reconciliation.", toolId);
            return Outcome.UNREGISTERED;
        }

        List<DomainEventPayload> events = tool.reconcilePresence(
                cabinetId, employeeId, toolStatus.isPresent(), LocalDateTime.now());

        if (events.isEmpty()) {
            return Outcome.NOOP;
        }

        // Append at expectedVersion+1; a concurrent writer at the same version
        // triggers AggregateConcurrencyException, rolling back this transaction.
        toolAggregates.save(toolId, tool.getVersion(), events);
        return Outcome.APPLIED;
    }
}
