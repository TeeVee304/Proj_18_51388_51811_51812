package stcsm.cqrs.projector;

import stcsm.cqrs.event.ToolReturnedEvent;
import stcsm.cqrs.event.ToolWithdrawnEvent;
import stcsm.model.Collaborator;
import stcsm.model.Loan;
import stcsm.model.LoanID;
import stcsm.model.Tool;
import stcsm.repository.CollaboratorRepository;
import stcsm.repository.LoanRepository;
import stcsm.repository.ToolRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class Projector {

    private static final Logger log = LoggerFactory.getLogger(Projector.class);

    private final ToolRepository toolRepository;
    private final LoanRepository loanRepository;
    private final CollaboratorRepository collaboratorRepository;

    public Projector(ToolRepository toolRepository,
                     LoanRepository loanRepository,
                     CollaboratorRepository collaboratorRepository) {
        this.toolRepository = toolRepository;
        this.loanRepository = loanRepository;
        this.collaboratorRepository = collaboratorRepository;
    }

    @Async
    @EventListener
    @Transactional
    public void on(ToolWithdrawnEvent event) {
        log.info("Projecting ToolWithdrawnEvent for tool {}", event.toolId());

        Tool tool = toolRepository.findById(event.toolId()).orElse(null);
        Collaborator collaborator = collaboratorRepository.findById(event.collaboratorId()).orElse(null);

        if (tool != null && collaborator != null) {
            // Update Tool status
            tool.setCurrentStatus(Tool.ToolStatus.IN_USE);
            tool.setLastUpdated(event.timestamp());
            toolRepository.save(tool);

            // Create Loan
            LoanID loanId = new LoanID();
            loanId.setToolId(tool.getId());
            loanId.setCollaboratorId(collaborator.getId());
            loanId.setWithdrawalDate(event.timestamp());

            Loan loan = new Loan();
            loan.setId(loanId);
            loan.setTool(tool);
            loan.setCollaborator(collaborator);
            loanRepository.save(loan);
        }
    }

    @Async
    @EventListener
    @Transactional
    public void on(ToolReturnedEvent event) {
        log.info("Projecting ToolReturnedEvent for tool {}", event.toolId());

        Tool tool = toolRepository.findById(event.toolId()).orElse(null);
        if (tool != null) {
            // Update Tool status
            tool.setCurrentStatus(Tool.ToolStatus.IN_CABINET);
            tool.setLastUpdated(event.timestamp());
            toolRepository.save(tool);

            // Close active loan
            loanRepository.findOpenLoanByToolId(tool.getId()).ifPresent(loan -> {
                loan.setReturnDate(event.timestamp());
                loanRepository.save(loan);
            });
        }
    }
}
