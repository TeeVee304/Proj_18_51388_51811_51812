package STCSM.toolmanager.cqrs.handler;

import STCSM.toolmanager.cqrs.aggregate.EventSourcedToolRepository;
import STCSM.toolmanager.cqrs.aggregate.ToolAggregate;
import STCSM.toolmanager.cqrs.command.CabinetCloseCommand;
import STCSM.toolmanager.cqrs.event.DomainEventPayload;
import STCSM.toolmanager.dto.CabinetCloseEventDTO;
import STCSM.toolmanager.service.CabinetService;
import STCSM.toolmanager.service.EmployeeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Handles CQRS commands for the tool manager domain.
 * <p>
 * The write side now decides exclusively against event-sourced aggregate state:
 * for each affected tool the aggregate is rehydrated from its event stream, the
 * transition is computed on that reconstructed state, and the resulting events
 * are appended with the expected version. The SQL tables are never consulted to
 * make a decision — they are downstream projections.
 */
@Service
public class CommandHandler {

    private static final Logger log = LoggerFactory.getLogger(CommandHandler.class);

    private final EventSourcedToolRepository toolAggregates;
    private final CabinetService cabinetService;
    private final EmployeeService employeeService;

    /**
     * Constructs the CommandHandler.
     *
     * @param toolAggregates  Event-sourced repository for tool aggregates.
     * @param cabinetService  Service used to validate cabinet existence (master data).
     * @param employeeService Service used to validate employee existence (master data).
     */
    public CommandHandler(EventSourcedToolRepository toolAggregates,
                          CabinetService cabinetService,
                          EmployeeService employeeService) {
        this.toolAggregates = toolAggregates;
        this.cabinetService = cabinetService;
        this.employeeService = employeeService;
    }

    /**
     * Handles a cabinet close command, deriving tool transitions from each
     * tool's event-sourced state.
     *
     * @param command The command describing the closed cabinet and observed tools.
     */
    @Transactional
    public void handle(CabinetCloseCommand command) {
        String cabinetId = command.cabinetId();
        CabinetCloseEventDTO eventDTO = command.eventDTO();

        // Validate master-data references (these remain classic CRUD entities).
        if (!cabinetService.exists(cabinetId)) {
            throw new IllegalArgumentException("Cabinet not found: " + cabinetId);
        }
        if (!employeeService.exists(eventDTO.getEmployeeId())) {
            throw new IllegalArgumentException("Employee not found: " + eventDTO.getEmployeeId());
        }

        LocalDateTime now = LocalDateTime.now();

        for (CabinetCloseEventDTO.ToolStatusDTO toolStatus : eventDTO.getTools()) {
            String toolId = toolStatus.getToolId();

            ToolAggregate tool = toolAggregates.load(toolId);
            if (!tool.isRegistered()) {
                // No genesis event: tool is unknown to the event-sourced model.
                // (The startup back-fill seeds genesis events for existing tools.)
                log.warn("Tool {} has no event stream; skipping cabinet-close reconciliation.", toolId);
                continue;
            }

            try {
                List<DomainEventPayload> events = tool.reconcilePresence(
                        cabinetId, eventDTO.getEmployeeId(), toolStatus.isPresent(), now);

                if (events.isEmpty()) {
                    log.debug("Tool {} unchanged on cabinet close; no event emitted.", toolId);
                    continue;
                }
                // Optimistic concurrency: append at expectedVersion+1; a concurrent
                // writer at the same version is rejected by the unique constraint.
                // (Conflict retry is tracked separately under the OCC hardening work.)
                toolAggregates.save(toolId, tool.getVersion(), events);
            } catch (RuntimeException e) {
                log.error("Failed to process cabinet-close transition for tool {}", toolId, e);
            }
        }
    }
}
