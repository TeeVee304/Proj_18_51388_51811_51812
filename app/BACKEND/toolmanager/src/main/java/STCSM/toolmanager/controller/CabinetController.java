package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.*;
import STCSM.toolmanager.repository.*;
import STCSM.toolmanager.dto.CabinetCloseEventDTO;
import STCSM.toolmanager.dto.CabinetOpenEventDTO;
import STCSM.toolmanager.security.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
    private final AuditService auditService;
    private final HttpServletRequest request;
    private final RestTemplate restTemplate;

    public CabinetController(CabinetRepository repo,
                             ToolRepository toolRepository,
                             CollaboratorRepository collaboratorRepository,
                             LoanRepository loanRepository,
                             AllocationRepository allocationRepository,
                             AuditService auditService,
                             HttpServletRequest request) {
        this.repo = repo;
        this.toolRepository = toolRepository;
        this.collaboratorRepository = collaboratorRepository;
        this.loanRepository = loanRepository;
        this.allocationRepository = allocationRepository;
        this.auditService = auditService;
        this.request = request;
        this.restTemplate = new RestTemplate();
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('SUPERVISOR', 'TECHNICIAN')")
    public List<Cabinet> getAll() { return repo.findAll(); }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR', 'TECHNICIAN')")
    public ResponseEntity<Cabinet> getById(@PathVariable String id) {
        return repo.findById(id).map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPERVISOR')")
    public Cabinet create(@RequestBody Cabinet cabinet) { return repo.save(cabinet); }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<Cabinet> update(@PathVariable String id, @RequestBody Cabinet updated) {
        if (!repo.existsById(id)) return ResponseEntity.notFound().build();
        updated.setId(id);
        return ResponseEntity.ok(repo.save(updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        if (!repo.existsById(id)) return ResponseEntity.notFound().build();
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/lock")
    @PreAuthorize("hasRole('SUPERVISOR')")
    public ResponseEntity<?> lock(@PathVariable String id) {
        return repo.findById(id).map(cabinet -> {
            cabinet.setNetworkStatus(Cabinet.NetworkStatus.OFFLINE);
            Cabinet saved = repo.save(cabinet);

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
                    auditService.log("SYSTEM", "REMOTE_LOCK", "CABINET_" + id, "SUCCESS", "Remote lock command sent to " + lockUrl, request);

                } catch (Exception e) {
                    remoteResult = "unreachable:" + e.getMessage();
                    log.warn("Could not reach cabinet {} at {} — {}", id, lockUrl, e.getMessage());
                    auditService.log("SYSTEM", "REMOTE_LOCK", "CABINET_" + id, "FAILURE", "Failed to reach cabinet: " + e.getMessage(), request);
                }
            }

            Map<String, Object> resp = new LinkedHashMap<>();
            resp.put("cabinet", saved);
            resp.put("remoteLock", remoteResult);
            return ResponseEntity.ok(resp);

        }).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/events/open")
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'SUPERVISOR')") 
    public ResponseEntity<String> cabinetOpened(
            @PathVariable String id,
            @Valid @RequestBody CabinetOpenEventDTO event) {

        if (!repo.existsById(id)) return ResponseEntity.notFound().build();
        if (!collaboratorRepository.existsById(event.getCollaboratorId())) {
            auditService.log(id, "CABINET_OPEN_ATTEMPT", "CABINET_" + id, "FAILURE", "Collaborator " + event.getCollaboratorId() + " not found", request);
            return ResponseEntity.badRequest().body("Collaborator not found");
        }

        auditService.log(id, "CABINET_OPEN", "CABINET_" + id, "SUCCESS", "Opened by " + event.getCollaboratorId(), request);
        return ResponseEntity.ok("Cabinet " + id + " opened by " + event.getCollaboratorId());
    }

    @PostMapping("/{id}/events/close")
    @PreAuthorize("hasAnyRole('TECHNICIAN', 'SUPERVISOR')") 
    public ResponseEntity<String> cabinetClosed(
            @PathVariable String id,
            @Valid @RequestBody CabinetCloseEventDTO event) {

        if (!repo.existsById(id)) return ResponseEntity.notFound().build();

        Collaborator collaborator = collaboratorRepository.findById(event.getCollaboratorId())
                .orElse(null);
        if (collaborator == null) {
            auditService.log(id, "CABINET_CLOSE_ATTEMPT", "CABINET_" + id, "FAILURE", "Collaborator " + event.getCollaboratorId() + " not found", request);
            return ResponseEntity.badRequest().body("Collaborator not found");
        }

        auditService.log(id, "CABINET_CLOSE", "CABINET_" + id, "SUCCESS", "Closed by " + collaborator.getId() + ". Inventory updated.", request);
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

    @GetMapping("/{id}/clearance-report")
    @PreAuthorize("hasRole('SUPERVISOR')")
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