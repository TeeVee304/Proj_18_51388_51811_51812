package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Collaborator;
import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.repository.CollaboratorRepository;
import STCSM.toolmanager.repository.LoanRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * Controlador REST responsável pela gestão de Colaboradores (Técnicos e Supervisores).
 * <p>
 * Disponibiliza endpoints CRUD básicos para o registo e listagem de recursos humanos
 * elegíveis para interagir com os armários inteligentes.
 */
@RestController
@RequestMapping("/collaborators")
public class CollaboratorController {

    private final CollaboratorRepository repo;
    private final LoanRepository loanRepository;

    /**
     * Instancia o controlador.
     *
     * @param repo Repositório de Colaboradores.
     * @param loanRepository Repositório de Alocações (Loans).
     */
    public CollaboratorController(CollaboratorRepository repo, LoanRepository loanRepository) {
        this.repo = repo;
        this.loanRepository = loanRepository;
    }

    /**
     * Obtém a listagem integral de colaboradores ativos e inativos no sistema.
     *
     * @return Lista contendo todos os registos {@link Collaborator}.
     */
    @GetMapping
    public List<Collaborator> getAll() { 
        return repo.findAll(); 
    }

    /**
     * Consulta um colaborador específico através do seu identificador único.
     *
     * @param id Identificador do colaborador (ex.: UID do cartão RFID).
     * @return O registo do colaborador envolto em {@link ResponseEntity}, ou HTTP 404 caso não exista.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Collaborator> getById(@PathVariable String id) {
        return repo.findById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Regista um novo colaborador na base de dados.
     *
     * @param collaborator Objeto DTO/Modelo com a informação do colaborador a persistir.
     * @return O colaborador guardado.
     */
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

        List<Map<String, String>> pending = openLoans.stream()
                .map(l -> Map.of(
                        "toolId",          l.getTool().getId(),
                        "description",     l.getTool().getDescription(),
                        "withdrawalDate",  l.getId().getWithdrawalDate().toString()
                ))
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("collaboratorId", id);
        result.put("canExit", pending.isEmpty());
        result.put("pendingReturns", pending);

        return ResponseEntity.ok(result);
    }
}