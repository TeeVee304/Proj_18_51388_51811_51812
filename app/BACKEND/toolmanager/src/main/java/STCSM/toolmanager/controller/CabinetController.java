package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.repository.CabinetRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import STCSM.toolmanager.dto.CabinetCloseEventDTO;
import STCSM.toolmanager.dto.CabinetOpenEventDTO;
import STCSM.toolmanager.model.Collaborator;
import STCSM.toolmanager.model.Loan;
import STCSM.toolmanager.model.LoanId;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.CollaboratorRepository;
import STCSM.toolmanager.repository.LoanRepository;
import STCSM.toolmanager.repository.ToolRepository;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/cabinets")
public class CabinetController {

    private final CabinetRepository repo;
    private final ToolRepository toolRepository;
    private final CollaboratorRepository collaboratorRepository;
    private final LoanRepository loanRepository;

    public CabinetController(CabinetRepository repo,
                             ToolRepository toolRepository,
                             CollaboratorRepository collaboratorRepository,
                             LoanRepository loanRepository) {
        this.repo = repo;
        this.toolRepository = toolRepository;
        this.collaboratorRepository = collaboratorRepository;
        this.loanRepository = loanRepository;
    }

    @GetMapping
    public List<Cabinet> getAll() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Cabinet> getById(@PathVariable String id) {
        return repo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Cabinet create(@RequestBody Cabinet cabinet) {
        return repo.save(cabinet);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Cabinet> update(@PathVariable String id, @RequestBody Cabinet updated) {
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

    @PutMapping("/{id}/lock")
    public ResponseEntity<Cabinet> lock(@PathVariable String id) {
        return repo.findById(id).map(cabinet -> {
            cabinet.setNetworkStatus(Cabinet.NetworkStatus.OFFLINE);
            return ResponseEntity.ok(repo.save(cabinet));
        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/events/open")
    public ResponseEntity<String> cabinetOpened(
            @PathVariable String id,
            @RequestBody CabinetOpenEventDTO event) {

        if (!repo.existsById(id)) return ResponseEntity.notFound().build();
        if (!collaboratorRepository.existsById(event.getCollaboratorId()))
            return ResponseEntity.badRequest().body("Collaborator not found");

        return ResponseEntity.ok("Cabinet " + id + " opened by " + event.getCollaboratorId());
    }

    @PostMapping("/{id}/events/close")
    public ResponseEntity<String> cabinetClosed(
            @PathVariable String id,
            @RequestBody CabinetCloseEventDTO event) {

        if (!repo.existsById(id)) return ResponseEntity.notFound().build();

        Collaborator collaborator = collaboratorRepository.findById(event.getCollaboratorId())
                .orElse(null);
        if (collaborator == null)
            return ResponseEntity.badRequest().body("Collaborator not found");

        LocalDateTime now = LocalDateTime.now();

        for (CabinetCloseEventDTO.ToolStatusDTO toolStatus : event.getTools()) {
            Tool tool = toolRepository.findById(toolStatus.getToolId()).orElse(null);
            if (tool == null) continue;

            if (!toolStatus.isPresent()) {
                tool.setCurrentStatus(Tool.ToolStatus.IN_USE);
                tool.setLastUpdated(now);
                toolRepository.save(tool);

                LoanId loanId = new LoanId();
                loanId.setToolId(tool.getId());
                loanId.setCollaboratorId(collaborator.getId());
                loanId.setWithdrawalDate(now);

                Loan loan = new Loan();
                loan.setId(loanId);
                loan.setTool(tool);
                loan.setCollaborator(collaborator);
                loanRepository.save(loan);

            } else {
                tool.setCurrentStatus(Tool.ToolStatus.IN_CABINET);
                tool.setLastUpdated(now);
                toolRepository.save(tool);
            }
        }

        return ResponseEntity.ok("Cabinet " + id + " closed. Inventory updated.");
    }
}