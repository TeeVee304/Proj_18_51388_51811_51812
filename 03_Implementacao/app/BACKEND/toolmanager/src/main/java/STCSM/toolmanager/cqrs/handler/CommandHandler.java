package STCSM.toolmanager.cqrs.handler;

import STCSM.toolmanager.cqrs.aggregate.AggregateConcurrencyException;
import STCSM.toolmanager.cqrs.command.CabinetCloseCommand;
import STCSM.toolmanager.dto.CabinetCloseEventDTO;
import STCSM.toolmanager.service.CabinetService;
import STCSM.toolmanager.service.EmployeeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Service responsible for orchestrating the execution of domain commands,
 * managing transactional boundaries, and handling aggregate concurrency conflicts.
 */
@Service
public class CommandHandler {

    private static final Logger log = LoggerFactory.getLogger(CommandHandler.class);

    private final ToolCommandExecutor executor;
    private final CabinetService cabinetService;
    private final EmployeeService employeeService;
    private final int maxAttempts;
    private final long backoffMs;

    /**
     * Constructs a new CommandHandler.
     *
     * @param executor        the executor responsible for applying specific tool commands
     * @param cabinetService  the service for cabinet validation
     * @param employeeService the service for employee validation
     * @param maxAttempts     the maximum number of retry attempts for concurrency conflicts
     * @param backoffMs       the base backoff delay in milliseconds between retries
     */
    public CommandHandler(ToolCommandExecutor executor,
                          CabinetService cabinetService,
                          EmployeeService employeeService,
                          @Value("${app.occ.max-attempts:5}") int maxAttempts,
                          @Value("${app.occ.backoff-ms:20}") long backoffMs) {
        this.executor = executor;
        this.cabinetService = cabinetService;
        this.employeeService = employeeService;
        this.maxAttempts = maxAttempts;
        this.backoffMs = backoffMs;
    }

    /**
     * Handles a CabinetCloseCommand by validating prerequisites and delegating
     * the reconciliation of each tool's status with retry logic.
     *
     * @param command the cabinet close command to handle
     * @throws IllegalArgumentException      if the cabinet or employee does not exist
     * @throws ConcurrencyExhaustedException if version conflicts persist after maximum retries
     */
    public void handle(CabinetCloseCommand command) {
        String cabinetId = command.cabinetId();
        CabinetCloseEventDTO eventDTO = command.eventDTO();

        
        if (!cabinetService.exists(cabinetId)) {
            throw new IllegalArgumentException("Cabinet not found: " + cabinetId);
        }
        if (!employeeService.exists(eventDTO.getEmployeeId())) {
            throw new IllegalArgumentException("Employee not found: " + eventDTO.getEmployeeId());
        }

        List<String> unresolved = new ArrayList<>();
        for (CabinetCloseEventDTO.ToolStatusDTO toolStatus : eventDTO.getTools()) {
            try {
                applyWithRetry(cabinetId, eventDTO.getEmployeeId(), toolStatus);
            } catch (AggregateConcurrencyException e) {
                log.error("Tool {} unresolved after {} attempts due to repeated version conflicts.",
                        toolStatus.getToolId(), maxAttempts);
                unresolved.add(toolStatus.getToolId());
            }
        }

        if (!unresolved.isEmpty()) {
            throw new ConcurrencyExhaustedException(unresolved);
        }
    }

    /**
     * Applies a tool status update, retrying in case of optimistic concurrency conflicts.
     *
     * @param cabinetId  the identifier of the cabinet
     * @param employeeId the identifier of the employee
     * @param toolStatus the status of the tool reported by the cabinet
     * @throws AggregateConcurrencyException if conflicts persist after maximum attempts
     */
    private void applyWithRetry(String cabinetId, String employeeId, CabinetCloseEventDTO.ToolStatusDTO toolStatus) {
        for (int attempt = 1; ; attempt++) {
            try {
                ToolCommandExecutor.Outcome outcome = executor.applyClose(cabinetId, employeeId, toolStatus);
                if (attempt > 1) {
                    log.info("Tool {} resolved on attempt {} (outcome {}).",
                            toolStatus.getToolId(), attempt, outcome);
                }
                return;
            } catch (AggregateConcurrencyException e) {
                if (attempt >= maxAttempts) {
                    throw e;
                }
                log.debug("Version conflict on tool {} (attempt {}/{}); retrying.",
                        toolStatus.getToolId(), attempt, maxAttempts);
                backoff(attempt);
            }
        }
    }

    /**
     * Applies an exponential backoff delay with jitter before retrying an operation.
     *
     * @param attempt the current attempt number
     */
    private void backoff(int attempt) {
        if (backoffMs <= 0) {
            return;
        }
        long delay = Math.min(backoffMs * attempt, 200L) + ThreadLocalRandom.current().nextLong(0, backoffMs + 1);
        try {
            Thread.sleep(delay);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted during OCC backoff", ie);
        }
    }
}
