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
 * Orchestrates CQRS commands for the tool manager domain.
 * <p>
 * This class is intentionally <b>not</b> {@code @Transactional}: it is the retry
 * boundary, and a retry must run on a fresh transaction (a transaction marked
 * rollback-only by a conflict cannot be reused). It loops over the tools and,
 * for each, delegates one transactional attempt to {@link ToolCommandExecutor},
 * retrying on {@link AggregateConcurrencyException} by re-rehydrating and
 * re-deciding. Because the aggregate decision is a pure function of state, a
 * retry whose transition was already recorded by the competing writer naturally
 * yields no events and terminates — retries converge instead of duplicating.
 */
@Service
public class CommandHandler {

    private static final Logger log = LoggerFactory.getLogger(CommandHandler.class);

    private final ToolCommandExecutor executor;
    private final CabinetService cabinetService;
    private final EmployeeService employeeService;
    private final int maxAttempts;
    private final long backoffMs;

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
     * Handles a cabinet close command, applying each tool's transition with
     * bounded optimistic-concurrency retries.
     *
     * @param command The command describing the closed cabinet and observed tools.
     * @throws IllegalArgumentException      if the cabinet or employee is unknown.
     * @throws ConcurrencyExhaustedException if any tool could not be applied
     *                                       within {@code maxAttempts}.
     */
    public void handle(CabinetCloseCommand command) {
        String cabinetId = command.cabinetId();
        CabinetCloseEventDTO eventDTO = command.eventDTO();

        // Validate master-data references (classic CRUD entities).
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
     * Applies one tool, retrying on version conflicts up to {@code maxAttempts}.
     * Each attempt re-rehydrates and re-decides inside the executor's fresh
     * transaction.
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

    /** Small jittered backoff to avoid a thundering herd at shift change. */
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
