package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.dto.CollaboratorClearanceDTO;
import STCSM.toolmanager.dto.PendingReturnDTO;
import STCSM.toolmanager.model.Collaborator;
import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.repository.CollaboratorRepository;
import STCSM.toolmanager.repository.LoanRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CollaboratorService {

    private final CollaboratorRepository collaboratorRepository;
    private final LoanRepository loanRepository;
    private final ApplicationEventPublisher eventPublisher;

    public List<Collaborator> getAll() {
        return collaboratorRepository.findAll();
    }

    public Collaborator getById(String id) {
        return collaboratorRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Collaborator not found with id: " + id));
    }

    @Transactional
    public Collaborator create(Collaborator collaborator) {
        Collaborator saved = collaboratorRepository.save(collaborator);
        eventPublisher.publishEvent(new AdminActionEvent(
                "COLLABORATOR_CREATED", "Collaborator", saved.getId(),
                toPayload(saved), "system"
        ));
        return saved;
    }

    @Transactional
    public Collaborator update(String id, Collaborator updated) {
        if (!collaboratorRepository.existsById(id)) {
            throw new EntityNotFoundException("Collaborator not found with id: " + id);
        }
        updated.setId(id);
        Collaborator saved = collaboratorRepository.save(updated);
        eventPublisher.publishEvent(new AdminActionEvent(
                "COLLABORATOR_UPDATED", "Collaborator", saved.getId(),
                toPayload(saved), "system"
        ));
        return saved;
    }

    /**
     * Soft delete: marca o colaborador como eliminado sem remover o registo.
     * Preserva a integridade referencial de empréstimos históricos (Loan).
     */
    @Transactional
    public void delete(String id) {
        Collaborator collaborator = collaboratorRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Collaborator not found with id: " + id));
        collaborator.setDeletedAt(LocalDateTime.now());
        collaboratorRepository.save(collaborator);
        eventPublisher.publishEvent(new AdminActionEvent(
                "COLLABORATOR_DELETED", "Collaborator", id,
                toPayload(collaborator), "system"
        ));
    }

    public CollaboratorClearanceDTO checkExitClearance(String id) {
        if (!collaboratorRepository.existsById(id)) {
            throw new EntityNotFoundException("Collaborator not found with id: " + id);
        }

        List<Loan> openLoans = loanRepository.findOpenLoansByCollaboratorId(id);

        List<PendingReturnDTO> pending = openLoans.stream()
                .map(l -> new PendingReturnDTO(
                        l.getTool().getId(),
                        l.getTool().getDescription(),
                        l.getId().getWithdrawalDate().toString()
                ))
                .toList();

        return new CollaboratorClearanceDTO(id, pending.isEmpty(), pending);
    }

    // --- Helpers ---

    private String toPayload(Collaborator c) {
        return String.format(
                "{\"id\":\"%s\",\"firstName\":\"%s\",\"lastName\":\"%s\",\"role\":\"%s\",\"suspended\":%b}",
                c.getId(), c.getFirstName(), c.getLastName(), c.getRole(), c.getSuspended()
        );
    }
}
