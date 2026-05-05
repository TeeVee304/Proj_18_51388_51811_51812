package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.*;
import STCSM.toolmanager.repository.*;
import STCSM.toolmanager.dto.CabinetCloseEventDTO;
import STCSM.toolmanager.dto.CabinetOpenEventDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/cabinets")
public class CabinetController {

    private static final Logger log = LoggerFactory.getLogger(CabinetController.class);

    private final CabinetRepository repo;
    private final ToolRepository toolRepository;
    private final CollaboratorRepository collaboratorRepository;
    private final LoanRepository loanRepository;
    private final AllocationRepository allocationRepository;
    private final RestTemplate restTemplate;

    public CabinetController(CabinetRepository repo,
                             ToolRepository toolRepository,
                             CollaboratorRepository collaboratorRepository,
                             LoanRepository loanRepository,
                             AllocationRepository allocationRepository) {
        this.repo = repo;
        this.toolRepository = toolRepository;
        this.collaboratorRepository = collaboratorRepository;
        this.loanRepository = loanRepository;
        this.allocationRepository = allocationRepository;
        this.restTemplate = new RestTemplate();
    }

    @GetMapping
    public List<Cabinet> getAll() { return repo.findAll(); }

    @GetMapping("/{id}")
    public ResponseEntity<Cabinet> getById(@PathVariable String id) {
        return repo.findById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Cabinet create(@RequestBody Cabinet cabinet) { return repo.save(cabinet); }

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

    /**
     * PUT /cabinets/{id}/lock
     *
     * 1. Muda networkStatus para OFFLINE na BD.
     * 2. Se o armário tiver ipAddress definido, envia PUT http://{ip}:5000/lock
     *    ao simulador/Raspberry Pi para trancagem física remota.
     * 3. Retorna o cabinet atualizado com informação sobre o resultado remoto.
     */
    @PutMapping("/{id}/lock")
    public ResponseEntity<?> lock(@PathVariable String id) {
        return repo.findById(id).map(cabinet -> {
            cabinet.setNetworkStatus(Cabinet.NetworkStatus.OFFLINE);
            Cabinet saved = repo.save(cabinet);

            // ── Comando remoto de trancagem ─────────────────────────────────
            String remoteResult = "no_ip_configured";

            if (cabinet.getIpAddress() != null && !cabinet.getIpAddress().isBlank()) {
                String lockUrl = "http://" + cabinet.getIpAddress() + ":5000/lock";
                try {
                    HttpHeaders headers = new HttpHeaders();
                    headers.setContentType(MediaType.APPLICATION_JSON);
                    String body = "{\"cabinetId\":\"" + id + "\"}";
                    HttpEntity<String> entity = new HttpEntity<>(body, headers);

                    ResponseEntity<String> response = restTemplate.exchange(
                            lockUrl, HttpMethod.PUT, entity, String.class
                    );
                    remoteResult = "ok:" + response.getStatusCode();
                    log.info("Remote lock sent to {} → {}", lockUrl, response.getStatusCode());

                } catch (Exception e) {
                    remoteResult = "unreachable:" + e.getMessage();
                    log.warn("Could not reach cabinet {} at {} — {}", id, lockUrl, e.getMessage());
                }
            }

            // Devolve o cabinet + resultado da chamada remota
            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("cabinet", saved);
            resp.put("remoteLock", remoteResult);
            return ResponseEntity.ok(resp);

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

                loanRepository.findOpenLoanByToolId(tool.getId()).ifPresent(loan -> {
                    loan.setReturnDate(now);
                    loanRepository.save(loan);
                });
            }
        }

        return ResponseEntity.ok("Cabinet " + id + " closed. Inventory updated.");
    }

    /**
     * GET /cabinets/{id}/clearance-report
     * Verifica se todas as ferramentas alocadas ao armário estão IN_CABINET.
     */
    @GetMapping("/{id}/clearance-report")
    public ResponseEntity<?> clearanceReport(@PathVariable String id) {
        if (!repo.existsById(id)) return ResponseEntity.notFound().build();

        List<Allocation> active = allocationRepository.findActiveAllocationsByCabinetId(id);

        List<Map<String, String>> missing = active.stream()
                .filter(a -> a.getTool().getCurrentStatus() != Tool.ToolStatus.IN_CABINET)
                .map(a -> Map.of(
                        "toolId",      a.getTool().getId(),
                        "description", a.getTool().getDescription(),
                        "status",      a.getTool().getCurrentStatus().name()
                ))
                .toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("cabinetId", id);
        result.put("cleared", missing.isEmpty());
        result.put("totalAllocated", active.size());
        result.put("missingTools", missing);

        return ResponseEntity.ok(result);
    }
}