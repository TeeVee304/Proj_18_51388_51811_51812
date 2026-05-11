package stcsm.service;

import stcsm.dto.ExitClearanceResponseDTO;
import stcsm.dto.PendingReturnDTO;
import stcsm.model.Collaborator;
import stcsm.model.Loan;
import stcsm.repository.CollaboratorRepository;
import stcsm.repository.LoanRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CollaboratorService {

    private final CollaboratorRepository repo;
    private final LoanRepository loanRepository;

    public List<Collaborator> getAll() {
        return repo.findAll();
    }

    public Collaborator getById(String id) {
        return repo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Collaborator not found with id: " + id));
    }

    @Transactional
    public Collaborator create(Collaborator collaborator) {
        return repo.save(collaborator);
    }

    @Transactional
    public Collaborator update(String id, Collaborator updated) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Collaborator not found with id: " + id);
        }
        updated.setId(id);
        return repo.save(updated);
    }

    @Transactional
    public void delete(String id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Collaborator not found with id: " + id);
        }
        repo.deleteById(id);
    }

    public ExitClearanceResponseDTO checkExitClearance(String id) {
        if (!repo.existsById(id)) {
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

        return new ExitClearanceResponseDTO(id, pending.isEmpty(), pending);
    }
}
