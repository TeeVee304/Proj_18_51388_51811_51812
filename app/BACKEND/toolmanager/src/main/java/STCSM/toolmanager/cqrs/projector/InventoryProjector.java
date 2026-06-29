package STCSM.toolmanager.cqrs.projector;

import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.cqrs.event.ToolReturnedEvent;
import STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent;
import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.model.LoanID;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.EmployeeRepository;
import STCSM.toolmanager.repository.LoanRepository;
import STCSM.toolmanager.repository.ToolRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Projector responsible for updating the read model (inventory and loans) from
 * tool domain events.
 * <p>
 * The {@code apply*} methods contain the actual read-model logic and are reused
 * by two drivers: the live {@code @Async @EventListener} handlers (normal
 * operation) and the {@code ProjectionRebuildService} (full replay from the
 * Event Store). Keeping the logic in one place guarantees a rebuilt read model
 * is identical to the live-projected one.
 */
@Service
public class InventoryProjector {

    private static final Logger log = LoggerFactory.getLogger(InventoryProjector.class);

    private final ToolRepository toolRepository;
    private final LoanRepository loanRepository;
    private final EmployeeRepository employeeRepository;

    /**
     * Constructs the InventoryProjector.
     *
     * @param toolRepository     Repository for tool entities.
     * @param loanRepository     Repository for loan entities.
     * @param employeeRepository Repository for employee entities.
     */
    public InventoryProjector(ToolRepository toolRepository,
                              LoanRepository loanRepository,
                              EmployeeRepository employeeRepository) {
        this.toolRepository = toolRepository;
        this.loanRepository = loanRepository;
        this.employeeRepository = employeeRepository;
    }

    // =====================================================================
    // Live projection handlers (asynchronous, normal operation)
    // =====================================================================

    /** Live handler: projects a tool withdrawal. */
    @Async
    @EventListener
    @Transactional
    public void on(ToolWithdrawnEvent event) {
        applyWithdrawn(event);
    }

    /** Live handler: projects a tool return. */
    @Async
    @EventListener
    @Transactional
    public void on(ToolReturnedEvent event) {
        applyReturned(event);
    }

    // Note: ToolRegisteredEvent is not published on the live path — the tool
    // read-model row is created synchronously by ToolService. The genesis event
    // is consumed only during a rebuild (see applyRegistered).

    // =====================================================================
    // Reusable apply logic (shared by live handlers and rebuild)
    // =====================================================================

    /**
     * Ensures the tool read-model row exists with its initial state. Idempotent:
     * on rebuild it upserts the existing row rather than failing.
     *
     * @param event The genesis event.
     */
    public void applyRegistered(ToolRegisteredEvent event) {
        Tool tool = toolRepository.findById(event.toolId()).orElseGet(() -> {
            Tool t = new Tool();
            t.setId(event.toolId());
            return t;
        });
        if (tool.getDescription() == null) {
            tool.setDescription(event.description());
        }
        tool.setStatus(Tool.ToolStatus.valueOf(event.initialStatus()));
        tool.setLastUpdated(event.occurredAt());
        toolRepository.save(tool);
    }

    /**
     * Projects a withdrawal: marks the tool IN_USE and opens a loan.
     *
     * @param event The withdrawal event.
     */
    public void applyWithdrawn(ToolWithdrawnEvent event) {
        log.info("Projecting ToolWithdrawnEvent for tool {}", event.toolId());

        Tool tool = toolRepository.findById(event.toolId()).orElse(null);
        if (tool == null) {
            log.error("InventoryProjector: Tool {} not found for ToolWithdrawnEvent. Read model will diverge.", event.toolId());
            return;
        }

        tool.setStatus(Tool.ToolStatus.IN_USE);
        tool.setLastUpdated(event.timestamp());
        toolRepository.save(tool);

        Employee employee = employeeRepository.findById(event.employeeId()).orElse(null);
        if (employee == null) {
            log.warn("InventoryProjector: Employee {} not found. Tool status updated without loan.", event.employeeId());
            return;
        }

        // Idempotency guard for replay: avoid duplicate open loans.
        if (loanRepository.findOpenLoanByToolId(tool.getId()).isPresent()) {
            return;
        }

        LoanID loanId = new LoanID();
        loanId.setToolId(tool.getId());
        loanId.setEmployeeId(employee.getId());
        loanId.setWithdrawalDate(event.timestamp());

        Loan loan = new Loan();
        loan.setId(loanId);
        loan.setTool(tool);
        loan.setEmployee(employee);
        loanRepository.save(loan);
    }

    /**
     * Projects a return: marks the tool IN_CABINET and closes the open loan.
     *
     * @param event The return event.
     */
    public void applyReturned(ToolReturnedEvent event) {
        log.info("Projecting ToolReturnedEvent for tool {}", event.toolId());

        Tool tool = toolRepository.findById(event.toolId()).orElse(null);
        if (tool == null) {
            log.error("InventoryProjector: Tool {} not found for ToolReturnedEvent. Read model will diverge.", event.toolId());
            return;
        }

        tool.setStatus(Tool.ToolStatus.IN_CABINET);
        tool.setLastUpdated(event.timestamp());
        toolRepository.save(tool);

        loanRepository.findOpenLoanByToolId(tool.getId()).ifPresentOrElse(
                loan -> {
                    loan.setReturnDate(event.timestamp());
                    loanRepository.save(loan);
                },
                () -> log.warn("InventoryProjector: No active loan found for tool {} to close.", tool.getId())
        );
    }
}
