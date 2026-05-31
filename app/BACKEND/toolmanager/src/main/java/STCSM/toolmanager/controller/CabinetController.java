package STCSM.toolmanager.controller;

import STCSM.toolmanager.dto.*;
import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.service.CabinetService;
import STCSM.toolmanager.service.AllocationService;
import STCSM.toolmanager.cqrs.command.CabinetCloseCommand;
import STCSM.toolmanager.cqrs.handler.CommandHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@RestController
@RequestMapping("/cabinets")
@PreAuthorize("hasRole('ADMIN')")
public class CabinetController {

    private static final Logger log = LoggerFactory.getLogger(CabinetController.class);

    private final CabinetService cabinetService;
    private final CommandHandler commandHandler;
    private final AllocationService allocationService;
    private final HttpServletRequest request;

    public CabinetController(CabinetService cabinetService,
                             CommandHandler commandHandler,
                             AllocationService allocationService,
                             HttpServletRequest request) {
        this.cabinetService = cabinetService;
        this.commandHandler = commandHandler;
        this.allocationService = allocationService;
        this.request = request;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public List<CabinetDTO> getAll() { 
        return cabinetService.getAll().stream().map(CabinetDTO::from).toList(); 
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<CabinetDTO> getById(@PathVariable String id) {
        try {
            return ResponseEntity.ok(CabinetDTO.from(cabinetService.getById(id)));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public ResponseEntity<CabinetDTO> create(@Valid @RequestBody CreateCabinetRequest cabinetReq) { 
        Cabinet cabinet = cabinetService.create(cabinetReq);
        return ResponseEntity.status(HttpStatus.CREATED).body(CabinetDTO.from(cabinet));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CabinetDTO> update(@PathVariable String id, @Valid @RequestBody UpdateCabinetRequest updatedReq) {
        try {
            Cabinet cabinet = cabinetService.update(id, updatedReq);
            return ResponseEntity.ok(CabinetDTO.from(cabinet));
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

    @PutMapping("/{id}/lock")
    public ResponseEntity<CabinetLockResultDTO> lock(@PathVariable String id) {
        try {
            String actor = SecurityContextHolder.getContext().getAuthentication().getName();
            CabinetLockResultDTO result = cabinetService.lockCabinet(id, actor, request);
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

        cabinetService.registerCabinetOpen(id, event, request);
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
            cabinetService.logCabinetCloseSuccess(id, event.getEmployeeId(), request);
            return ResponseEntity.accepted().body("Cabinet " + id + " close event accepted for processing.");
        } catch (IllegalArgumentException e) {
            cabinetService.logCabinetCloseFailure(id, e.getMessage(), request);
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (DataIntegrityViolationException e) {
            log.warn("Concurrency conflict for cabinet {}: {}", id, e.getMessage());
            cabinetService.logCabinetCloseFailure(id, "Concurrency conflict detected", request);
            return ResponseEntity.status(HttpStatus.CONFLICT).body("Concurrency conflict detected. Please retry.");
        } catch (Exception e) {
            log.error("Error processing close event for cabinet {}", id, e);
            cabinetService.logCabinetCloseFailure(id, "Internal failure processing event", request);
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

    @GetMapping("/{id}/clearance-report")
    public ResponseEntity<ClearanceReportDTO> clearanceReport(@PathVariable String id) {
        try {
            String actor = SecurityContextHolder.getContext().getAuthentication().getName();
            ClearanceReportDTO report = cabinetService.generateClearanceReport(id, actor, request);
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * GET /cabinets/{id}/tools
     * Lista ferramentas atualmente alocadas ao armário (exitDate IS NULL).
     * Movido de AllocationController para CabinetController por razões de coesão do domínio.
     */
    @GetMapping("/{id}/tools")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<?> getToolsInCabinet(@PathVariable String id) {
        try {
            List<Tool> tools = allocationService.getToolsInCabinet(id);
            List<Map<String, Object>> result = tools.stream().map(t -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", t.getId());
                m.put("description", t.getDescription());
                m.put("currentStatus", t.getStatus().name());
                return m;
            }).toList();
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}
