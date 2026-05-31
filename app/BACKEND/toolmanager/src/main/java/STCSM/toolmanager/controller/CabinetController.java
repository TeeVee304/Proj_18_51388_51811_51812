package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.*;
import STCSM.toolmanager.service.CabinetService;
import STCSM.toolmanager.service.AllocationService;
import STCSM.toolmanager.security.AuditService;
import STCSM.toolmanager.dto.CabinetCloseEventDTO;
import STCSM.toolmanager.dto.CabinetOpenEventDTO;
import STCSM.toolmanager.dto.CabinetLockResultDTO;
import STCSM.toolmanager.dto.ClearanceReportDTO;
import STCSM.toolmanager.cqrs.command.CabinetCloseCommand;
import STCSM.toolmanager.cqrs.handler.CommandHandler;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

@RestController
@RequestMapping("/cabinets")
@PreAuthorize("hasRole('ADMIN')")
public class CabinetController {

    private static final Logger log = LoggerFactory.getLogger(CabinetController.class);

    private final CabinetService cabinetService;
    private final AllocationService allocationService;
    private final CommandHandler commandHandler;
    private final AuditService auditService;
    private final HttpServletRequest request;

    public CabinetController(CabinetService cabinetService,
                             AllocationService allocationService,
                             CommandHandler commandHandler,
                             AuditService auditService,
                             HttpServletRequest request) {
        this.cabinetService = cabinetService;
        this.allocationService = allocationService;
        this.commandHandler = commandHandler;
        this.auditService = auditService;
        this.request = request;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public List<Cabinet> getAll() { 
        return cabinetService.getAll(); 
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<Cabinet> getById(@PathVariable String id) {
        try {
            return ResponseEntity.ok(cabinetService.getById(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/{id}/tools")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<List<java.util.Map<String, Object>>> getToolsForCabinet(@PathVariable String id) {
        try {
            List<Tool> tools = allocationService.getToolsInCabinet(id);
            List<java.util.Map<String, Object>> result = tools.stream().map(t -> {
                java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
                m.put("id", t.getId());
                m.put("description", t.getDescription());
                m.put("currentStatus", t.getStatus().name());
                return m;
            }).toList();
            return ResponseEntity.ok(result);
        } catch (jakarta.persistence.EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public Cabinet create(@RequestBody Cabinet cabinet) { 
        return cabinetService.create(cabinet); 
    }

    @PutMapping("/{id}")
    public ResponseEntity<Cabinet> update(@PathVariable String id, @RequestBody Cabinet updated) {
        try {
            return ResponseEntity.ok(cabinetService.update(id, updated));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        try {
            cabinetService.delete(id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * PUT /cabinets/{id}/lock
     *
     * 1. Muda networkStatus para OFFLINE na BD.
     * 2. Se o armário tiver ipAddress definido, envia PUT http://{ip}:5000/lock
     *    ao simulador/Raspberry Pi para trancagem física remota.
     * 3. Retorna o cabinet atualizado com informação sobre o resultado remoto e regista no AuditLog de Segurança.
     */
    @PutMapping("/{id}/lock")
    public ResponseEntity<CabinetLockResultDTO> lock(@PathVariable String id) {
        try {
            CabinetLockResultDTO result = cabinetService.lockCabinet(id);
            String actor = SecurityContextHolder.getContext().getAuthentication().getName();
            if (result.remoteLock() != null && result.remoteLock().startsWith("ok")) {
                auditService.log(actor, "REMOTE_LOCK", "CABINET_" + id, "SUCCESS", "Remote lock command sent successfully", request);
            } else {
                auditService.log(actor, "REMOTE_LOCK", "CABINET_" + id, "FAILURE", "Remote lock failed: " + result.remoteLock(), request);
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/{id}/events/open")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<String> cabinetOpened(
            @PathVariable String id,
            @RequestBody CabinetOpenEventDTO event) {

        auditService.log(id, "CABINET_OPEN", "CABINET_" + id, "SUCCESS", "Opened by " + event.getEmployeeId(), request);
        return ResponseEntity.ok("Cabinet " + id + " opened by " + event.getEmployeeId());
    }

    @PostMapping("/{id}/events/close")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<String> cabinetClosed(
            @PathVariable String id,
            @RequestBody CabinetCloseEventDTO event) {

        try {
            CabinetCloseCommand command = new CabinetCloseCommand(id, event);
            commandHandler.handle(command);
            auditService.log(id, "CABINET_CLOSE", "CABINET_" + id, "SUCCESS", "Closed by " + event.getEmployeeId() + ". Inventory updated via CQRS.", request);
            return ResponseEntity.accepted().body("Cabinet " + id + " close event accepted for processing.");
        } catch (IllegalArgumentException e) {
            auditService.log(id, "CABINET_CLOSE_ATTEMPT", "CABINET_" + id, "FAILURE", e.getMessage(), request);
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (DataIntegrityViolationException e) {
            log.warn("Concurrency conflict for cabinet {}: {}", id, e.getMessage());
            auditService.log(id, "CABINET_CLOSE_ATTEMPT", "CABINET_" + id, "FAILURE", "Concurrency conflict detected", request);
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Concurrency conflict detected. Please retry.");
        } catch (Exception e) {
            log.error("Error processing close event for cabinet {}", id, e);
            auditService.log(id, "CABINET_CLOSE_ATTEMPT", "CABINET_" + id, "FAILURE", "Internal failure processing event", request);
            return ResponseEntity.internalServerError().body("Failed to process event.");
        }
    }

    @PostMapping("/{id}/heartbeat")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<Void> heartbeat(@PathVariable String id) {
        try {
            cabinetService.registerHeartbeat(id);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * GET /cabinets/{id}/clearance-report
     * Verifica se todas as ferramentas alocadas ao armário estão IN_CABINET.
     */
    @GetMapping("/{id}/clearance-report")
    public ResponseEntity<ClearanceReportDTO> clearanceReport(@PathVariable String id) {
        try {
            String actor = SecurityContextHolder.getContext().getAuthentication().getName();
            ClearanceReportDTO report = cabinetService.generateClearanceReport(id, actor);
            
            if (report.cleared()) {
                auditService.log(actor, "EMIT_CLEARANCE_REPORT", "CABINET_" + id, "SUCCESS", "Cabinet successfully cleared.", request);
            } else {
                auditService.log(actor, "EMIT_CLEARANCE_REPORT", "CABINET_" + id, "FAILURE", "Cabinet clearance failed. " + report.missingTools().size() + " missing tools.", request);
            }
            
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}
