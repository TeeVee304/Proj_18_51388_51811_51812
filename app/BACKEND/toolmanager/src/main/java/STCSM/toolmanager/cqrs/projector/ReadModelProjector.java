package STCSM.toolmanager.cqrs.projector;

import STCSM.toolmanager.cqrs.event.ToolReturnedEvent;
import STCSM.toolmanager.cqrs.event.ToolWithdrawnEvent;
import STCSM.toolmanager.model.Collaborator;
import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.model.LoanId;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.CollaboratorRepository;
import STCSM.toolmanager.repository.LoanRepository;
import STCSM.toolmanager.repository.ToolRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReadModelProjector {

    private static final Logger log = LoggerFactory.getLogger(ReadModelProjector.class);

    private final ToolRepository toolRepository;
    private final LoanRepository loanRepository;
    private final CollaboratorRepository collaboratorRepository;

    public ReadModelProjector(ToolRepository toolRepository,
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
            LoanId loanId = new LoanId();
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
