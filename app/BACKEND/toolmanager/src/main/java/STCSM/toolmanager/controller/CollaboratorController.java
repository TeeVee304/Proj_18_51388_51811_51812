package STCSM.toolmanager.controller;

import STCSM.toolmanager.dto.CollaboratorDTO;
import STCSM.toolmanager.model.Collaborator;
import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.repository.CollaboratorRepository;
import STCSM.toolmanager.repository.LoanRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/collaborators")
@PreAuthorize("hasRole('SUPERVISOR')")
public class CollaboratorController {

    private final CollaboratorRepository repo;
    private final LoanRepository loanRepository;

    public CollaboratorController(CollaboratorRepository repo, LoanRepository loanRepository) {
        this.repo = repo;
        this.loanRepository = loanRepository;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPERVISOR', 'TECHNICIAN')")
    public List<CollaboratorDTO> getAll() {
        return repo.findAll().stream().map(CollaboratorDTO::from).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR', 'TECHNICIAN')")
    public ResponseEntity<CollaboratorDTO> getById(@PathVariable String id) {
        return repo.findById(id).map(c -> ResponseEntity.ok(CollaboratorDTO.from(c))).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Collaborator create(@RequestBody Collaborator collaborator) {
        return repo.save(collaborator);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Collaborator> update(@PathVariable String id, @RequestBody Collaborator updated) {
        if (!repo.existsById(id)) return ResponseEntity.notFound().build();
        updated.setId(id);
        return ResponseEntity.ok(repo.save(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        if (!repo.existsById(id)) return ResponseEntity.notFound().build();
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }



    /**
     * GET /collaborators/{id}/exit-clearance
     * Verifica se o técnico tem ferramentas por devolver.
     * canExit:false bloqueia a saída do hangar.
     */
    @GetMapping("/{id}/exit-clearance")
    public ResponseEntity<?> exitClearance(@PathVariable String id) {
        if (!repo.existsById(id)) return ResponseEntity.notFound().build();

        List<Loan> openLoans = loanRepository.findOpenLoansByCollaboratorId(id);

        List<Map<String, String>> pending = openLoans.stream().map(l -> Map.of("toolId", l.getTool().getId(), "description", l.getTool().getDescription(), "withdrawalDate", l.getId().getWithdrawalDate().toString())).toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("collaboratorId", id);
        result.put("canExit", pending.isEmpty());
        result.put("pendingReturns", pending);

        return ResponseEntity.ok(result);
    }
}