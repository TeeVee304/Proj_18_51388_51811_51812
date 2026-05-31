package STCSM.toolmanager.cqrs.projector;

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
 * Projector responsible for updating the read model (inventory and loans) based on domain events.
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
     * @param toolRepository Repository for tool entities.
     * @param loanRepository Repository for loan entities.
     * @param employeeRepository Repository for employee entities.
     */
    public InventoryProjector(ToolRepository toolRepository,
                              LoanRepository loanRepository,
                              EmployeeRepository employeeRepository) {
        this.toolRepository = toolRepository;
        this.loanRepository = loanRepository;
        this.employeeRepository = employeeRepository;
    }

    /**
     * Handles the ToolWithdrawnEvent to update tool status and create a loan.
     *
     * @param event The tool withdrawn event.
     */
    @Async
    @EventListener
    @Transactional
    public void on(ToolWithdrawnEvent event) {
        log.info("Projecting ToolWithdrawnEvent for tool {}", event.toolId());

        Tool tool = toolRepository.findById(event.toolId()).orElse(null);
        Employee employee = employeeRepository.findById(event.employeeId()).orElse(null);

        if (tool == null) {
            log.error("InventoryProjector: Tool {} not found for event ToolWithdrawnEvent. Read model will diverge.", event.toolId());
            return;
        }

        if (employee == null) {
            log.warn("InventoryProjector: Employee {} not found. Proceeding with tool status update only.", event.employeeId());
            tool.setStatus(Tool.ToolStatus.IN_USE);
            tool.setLastUpdated(event.timestamp());
            toolRepository.save(tool);
            return;
        }

        // Update Tool status
        tool.setStatus(Tool.ToolStatus.IN_USE);
        tool.setLastUpdated(event.timestamp());
        toolRepository.save(tool);

        // Create Loan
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
     * Handles the ToolReturnedEvent to update tool status and close the active loan.
     *
     * @param event The tool returned event.
     */
    @Async
    @EventListener
    @Transactional
    public void on(ToolReturnedEvent event) {
        log.info("Projecting ToolReturnedEvent for tool {}", event.toolId());

        Tool tool = toolRepository.findById(event.toolId()).orElse(null);
        if (tool == null) {
            log.error("InventoryProjector: Tool {} not found for event ToolReturnedEvent. Read model will diverge.", event.toolId());
            return;
        }

        // Update Tool status
        tool.setStatus(Tool.ToolStatus.IN_CABINET);
        tool.setLastUpdated(event.timestamp());
        toolRepository.save(tool);

        // Close active loan
        loanRepository.findOpenLoanByToolId(tool.getId()).ifPresentOrElse(
            loan -> {
                loan.setReturnDate(event.timestamp());
                loanRepository.save(loan);
            },
            () -> log.warn("InventoryProjector: No active loan found for tool {} to close.", tool.getId())
        );
    }

}
