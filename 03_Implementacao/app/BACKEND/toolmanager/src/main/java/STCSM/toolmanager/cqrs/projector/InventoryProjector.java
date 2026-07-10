package STCSM.toolmanager.cqrs.projector;

import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.cqrs.event.ToolReturnedEvent;
import STCSM.toolmanager.cqrs.event.ToolStatusForcedEvent;
import STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent;
import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.model.LoanID;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.gate.GateSyncQueue;
import STCSM.toolmanager.repository.EmployeeRepository;
import STCSM.toolmanager.repository.LoanRepository;
import STCSM.toolmanager.repository.ToolRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Projector responsible for updating the read model based on tool inventory domain events.
 * Updates tool statuses, manages loans, and flags employees for gate synchronization.
 */
@Service
public class InventoryProjector {

    private static final Logger log = LoggerFactory.getLogger(InventoryProjector.class);

    private final ToolRepository toolRepository;
    private final LoanRepository loanRepository;
    private final EmployeeRepository employeeRepository;
    private final GateSyncQueue gateSyncQueue;


    /**
     * Constructs a new InventoryProjector.
     *
     * @param toolRepository     the repository for updating tool read models
     * @param loanRepository     the repository for managing loan records
     * @param employeeRepository the repository for looking up employee details
     * @param gateSyncQueue      the queue for flagging gate synchronization requirements
     */
    public InventoryProjector(ToolRepository toolRepository,
                              LoanRepository loanRepository,
                              EmployeeRepository employeeRepository,
                              GateSyncQueue gateSyncQueue) {
        this.toolRepository = toolRepository;
        this.loanRepository = loanRepository;
        this.employeeRepository = employeeRepository;
        this.gateSyncQueue = gateSyncQueue;
    }

    
    
    

    /**
     * Applies a ToolRegisteredEvent to initialize or update a tool in the read model.
     *
     * @param event the domain event containing tool registration details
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
     * Applies a ToolWithdrawnEvent to update tool status to IN_USE and open a new loan record.
     *
     * @param event the domain event containing tool withdrawal details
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

        gateSyncQueue.markDirty(event.employeeId());

        Employee employee = employeeRepository.findById(event.employeeId()).orElse(null);
        if (employee == null) {
            log.warn("InventoryProjector: Employee {} not found. Tool status updated without loan.", event.employeeId());
            return;
        }

        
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
     * Applies a ToolReturnedEvent to update tool status to IN_CABINET and close any open loan record.
     *
     * @param event the domain event containing tool return details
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

        gateSyncQueue.markDirty(event.employeeId());

        loanRepository.findOpenLoanByToolId(tool.getId()).ifPresentOrElse(
                loan -> {
                    loan.setReturnDate(event.timestamp());
                    loanRepository.save(loan);
                },
                () -> log.warn("InventoryProjector: No active loan found for tool {} to close.", tool.getId())
        );
    }

    /**
     * Applies a ToolStatusForcedEvent (administrator override, UC04) to the read model.
     * Unlike withdraw/return, this does not touch loan records: it represents an explicit
     * administrative correction rather than a physical withdrawal/return detected at a cabinet.
     *
     * @param event the domain event containing the forced status details
     */
    public void applyForced(ToolStatusForcedEvent event) {
        log.info("Projecting ToolStatusForcedEvent for tool {} -> {} (by {})",
                event.toolId(), event.newStatus(), event.adminId());

        Tool tool = toolRepository.findById(event.toolId()).orElse(null);
        if (tool == null) {
            log.error("InventoryProjector: Tool {} not found for ToolStatusForcedEvent. Read model will diverge.", event.toolId());
            return;
        }

        tool.setStatus(Tool.ToolStatus.valueOf(event.newStatus()));
        tool.setLastUpdated(event.timestamp());
        toolRepository.save(tool);
    }
}
