package STCSM.toolmanager.cqrs.handler;

import STCSM.toolmanager.cqrs.aggregate.EventSourcedToolRepository;
import STCSM.toolmanager.cqrs.aggregate.ToolAggregate;
import STCSM.toolmanager.cqrs.event.DomainEventPayload;
import STCSM.toolmanager.dto.CabinetCloseEventDTO;
import STCSM.toolmanager.model.Tool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Executor responsible for applying specific tool-related domain commands
 * within transactional boundaries, directly interacting with aggregates.
 */
@Service
public class ToolCommandExecutor {

    private static final Logger log = LoggerFactory.getLogger(ToolCommandExecutor.class);

    private final EventSourcedToolRepository toolAggregates;

    /**
     * Constructs a new ToolCommandExecutor.
     *
     * @param toolAggregates the repository for loading and saving tool aggregates
     */
    public ToolCommandExecutor(EventSourcedToolRepository toolAggregates) {
        this.toolAggregates = toolAggregates;
    }

    /**
     * Represents the outcome of an aggregate command execution.
     */
    public enum Outcome {
        /**
         * State was mutated and new events were appended.
         */
        APPLIED,
        /**
         * The command resulted in no state change.
         */
        NOOP,
        /**
         * The target aggregate does not exist or has no prior events.
         */
        UNREGISTERED
    }

    /**
     * Applies a cabinet close reconciliation to a specific tool aggregate.
     *
     * @param cabinetId  the identifier of the cabinet
     * @param employeeId the identifier of the employee
     * @param toolStatus the detected status of the tool
     * @return the outcome of the operation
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

        
        
        toolAggregates.save(toolId, tool.getVersion(), events);
        return Outcome.APPLIED;
    }

    /**
     * Applies an administrative status override to a tool aggregate (UC04 - Forcar Transicao
     * de Estado), bypassing the normal withdraw/return reconciliation.
     *
     * @param toolId    the identifier of the tool
     * @param newStatus the status to force
     * @param adminId   the authenticated administrator performing the override
     * @param reason    justification for the override (kept for audit)
     * @return the outcome of the operation
     */
    @Transactional
    public Outcome applyForceStatus(String toolId, Tool.ToolStatus newStatus, String adminId, String reason) {
        ToolAggregate tool = toolAggregates.load(toolId);
        if (!tool.isRegistered()) {
            log.warn("Tool {} has no event stream; cannot force status.", toolId);
            return Outcome.UNREGISTERED;
        }

        List<DomainEventPayload> events = tool.forceStatus(newStatus, adminId, reason, LocalDateTime.now());
        if (events.isEmpty()) {
            return Outcome.NOOP;
        }

        toolAggregates.save(toolId, tool.getVersion(), events);
        return Outcome.APPLIED;
    }
}
