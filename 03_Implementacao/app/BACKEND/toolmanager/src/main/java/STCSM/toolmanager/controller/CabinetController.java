package STCSM.toolmanager.controller;

import STCSM.toolmanager.dto.*;
import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.service.CabinetService;
import STCSM.toolmanager.service.AllocationService;
import STCSM.toolmanager.cqrs.command.CabinetCloseCommand;
import STCSM.toolmanager.cqrs.handler.CommandHandler;
import STCSM.toolmanager.cqrs.handler.ConcurrencyExhaustedException;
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


/**
 * Controller managing operations and events for tool cabinets.
 */
@RestController
@RequestMapping("/cabinets")
@PreAuthorize("hasRole('ADMIN')")
public class CabinetController {

    private static final Logger log = LoggerFactory.getLogger(CabinetController.class);

    private final CabinetService cabinetService;
    private final CommandHandler commandHandler;
    private final AllocationService allocationService;
    private final HttpServletRequest request;

    /**
     * Constructs the controller.
     *
     * @param cabinetService service managing cabinet domain operations
     * @param commandHandler handler for CQRS commands
     * @param allocationService service for tool allocations
     * @param request HTTP request for audit logging context
     */
    public CabinetController(CabinetService cabinetService,
                             CommandHandler commandHandler,
                             AllocationService allocationService,
                             HttpServletRequest request) {
        this.cabinetService = cabinetService;
        this.commandHandler = commandHandler;
        this.allocationService = allocationService;
        this.request = request;
    }

    
    /**
     * Retrieves all cabinets.
     *
     * @return list of cabinets
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public List<CabinetDTO> getAll() { 
        return cabinetService.getAll().stream().map(CabinetDTO::from).toList(); 
    }

    
    /**
     * Retrieves a cabinet by its ID.
     *
     * @param id cabinet identifier
     * @return the cabinet data
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<CabinetDTO> getById(@PathVariable String id) {
        return ResponseEntity.ok(CabinetDTO.from(cabinetService.getById(id)));
    }

    
    /**
     * Creates a new cabinet.
     *
     * @param cabinetReq creation payload
     * @return the created cabinet
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<CabinetDTO> create(@Valid @RequestBody CreateCabinetRequest cabinetReq) {
        Cabinet cabinet = cabinetService.create(cabinetReq);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header("X-Cabinet-Hmac-Secret", cabinet.getHmacSecret())
                .body(CabinetDTO.from(cabinet));
    }

    
    /**
     * Updates an existing cabinet.
     *
     * @param id cabinet identifier
     * @param updatedReq update payload
     * @return the updated cabinet
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<CabinetDTO> update(@PathVariable String id, @Valid @RequestBody UpdateCabinetRequest updatedReq) {
        return ResponseEntity.ok(CabinetDTO.from(cabinetService.update(id, updatedReq)));
    }

    
    /**
     * Deletes a cabinet.
     *
     * @param id cabinet identifier
     * @return HTTP 204 No Content
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        cabinetService.delete(id);
        return ResponseEntity.noContent().build();
    }

    
    /**
     * Remotely locks a cabinet.
     *
     * @param id cabinet identifier
     * @return result of the locking operation
     */
    @PutMapping("/{id}/lock")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<CabinetLockResultDTO> lock(@PathVariable String id) {
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(cabinetService.lockCabinet(id, actor, request));
    }

    
    /**
     * Remotely unlocks a cabinet.
     *
     * @param id cabinet identifier
     * @return result of the unlocking operation
     */
    @PutMapping("/{id}/unlock")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<CabinetLockResultDTO> unlock(@PathVariable String id) {
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(cabinetService.unlockCabinet(id, actor, request));
    }


    /**
     * Suspends a cabinet (bypass mode) — UC05: "Suspender Armário (Bypass)".
     * Restricted to Supervisor/Admin, matching the actor in the use case.
     *
     * @param id cabinet identifier
     * @return the outcome, including any tools pending manual reconciliation
     */
    @PutMapping("/{id}/suspend")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<CabinetSuspendResultDTO> suspend(@PathVariable String id) {
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(cabinetService.suspendCabinet(id, actor, request));
    }


    /**
     * Resumes a cabinet from bypass mode, restoring normal monitoring and alerts.
     *
     * @param id cabinet identifier
     * @return confirmation that the cabinet is no longer suspended
     */
    @PutMapping("/{id}/resume")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<CabinetSuspendResultDTO> resume(@PathVariable String id) {
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(cabinetService.resumeCabinet(id, actor, request));
    }


    /**
     * Processes a physical door open event for a cabinet.
     *
     * @param id cabinet identifier
     * @param event the physical event details
     * @return confirmation response
     */
    @PostMapping("/{id}/events/open")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<String> cabinetOpened(
            @PathVariable String id,
            @RequestBody CabinetOpenEventDTO event) {

        cabinetService.registerCabinetOpen(id, event, request);
        return ResponseEntity.ok("Cabinet " + id + " opened by " + event.getEmployeeId());
    }

    
    /**
     * Processes a physical door close event for a cabinet.
     *
     * @param id cabinet identifier
     * @param event the physical event details with inventory changes
     * @return acceptance or error message depending on success
     */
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
        } catch (ConcurrencyExhaustedException e) {
            log.warn("Cabinet {} close: tools unresolved after OCC retries: {}", id, e.getUnresolvedToolIds());
            cabinetService.logCabinetCloseFailure(id, "Concurrency conflict on tools " + e.getUnresolvedToolIds(), request);
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Concurrency conflict on tools " + e.getUnresolvedToolIds() + ". Please retry.");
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

    
    /**
     * Receives a heartbeat ping from the cabinet hardware.
     *
     * @param id cabinet identifier
     * @return HTTP 200 OK
     */
    @PostMapping("/{id}/heartbeat")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<Void> heartbeat(@PathVariable String id) {
        cabinetService.registerHeartbeat(id);
        return ResponseEntity.ok().build();
    }

    
    /**
     * Generates a facility-wide clearance report: a single release verdict
     * aggregating the inventory state of every active cabinet ("aircraft may /
     * may not be released to service"), with a per-cabinet breakdown.
     *
     * @return the facility clearance report
     */
    @GetMapping("/clearance-report")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<FacilityClearanceReportDTO> facilityClearanceReport() {
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(cabinetService.generateFacilityClearanceReport(actor, request));
    }


    /**
     * Generates a clearance report detailing tool status in the cabinet.
     *
     * @param id cabinet identifier
     * @return the clearance report
     */
    @GetMapping("/{id}/clearance-report")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<ClearanceReportDTO> clearanceReport(@PathVariable String id) {
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(cabinetService.generateClearanceReport(id, actor, request));
    }

    
    /**
     * Fetches all tools stored inside a specific cabinet.
     *
     * @param id cabinet identifier
     * @return a list of simple tool representations
     */
    @GetMapping("/{id}/tools")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<?> getToolsInCabinet(@PathVariable String id) {
        List<Tool> tools = allocationService.getToolsInCabinet(id);
        List<Map<String, Object>> result = tools.stream().map(t -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("description", t.getDescription());
            m.put("currentStatus", t.getStatus().name());
            return m;
        }).toList();
        return ResponseEntity.ok(result);
    }
}
