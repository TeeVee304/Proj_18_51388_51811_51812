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
 * Controller for managing cabinets and their operations.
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
     * Gets all cabinets.
     * @return List of all cabinets.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public List<CabinetDTO> getAll() { 
        return cabinetService.getAll().stream().map(CabinetDTO::from).toList(); 
    }

    /**
     * Gets a cabinet by its ID.
     * @param id The cabinet ID.
     * @return The cabinet data.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<CabinetDTO> getById(@PathVariable String id) {
        return ResponseEntity.ok(CabinetDTO.from(cabinetService.getById(id)));
    }

    /**
     * Creates a new cabinet.
     * @param cabinetReq The cabinet creation request.
     * @return The created cabinet.
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<CabinetDTO> create(@Valid @RequestBody CreateCabinetRequest cabinetReq) { 
        Cabinet cabinet = cabinetService.create(cabinetReq);
        return ResponseEntity.status(HttpStatus.CREATED).body(CabinetDTO.from(cabinet));
    }

    /**
     * Updates an existing cabinet.
     * @param id The cabinet ID.
     * @param updatedReq The cabinet update request.
     * @return The updated cabinet.
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<CabinetDTO> update(@PathVariable String id, @Valid @RequestBody UpdateCabinetRequest updatedReq) {
        return ResponseEntity.ok(CabinetDTO.from(cabinetService.update(id, updatedReq)));
    }

    /**
     * Deletes a cabinet.
     * @param id The cabinet ID.
     * @return No content.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        cabinetService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Locks a cabinet.
     * @param id The cabinet ID.
     * @return The lock result.
     */
    @PutMapping("/{id}/lock")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<CabinetLockResultDTO> lock(@PathVariable String id) {
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(cabinetService.lockCabinet(id, actor, request));
    }

    /**
     * Unlocks a cabinet.
     * @param id The cabinet ID.
     * @return The unlock result.
     */
    @PutMapping("/{id}/unlock")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<CabinetLockResultDTO> unlock(@PathVariable String id) {
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(cabinetService.unlockCabinet(id, actor, request));
    }

    /**
     * Handles cabinet open event.
     * @param id The cabinet ID.
     * @param event The open event data.
     * @return Confirmation message.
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
     * Handles cabinet close event.
     * @param id The cabinet ID.
     * @param event The close event data.
     * @return Accepted response or error message.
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
     * Registers a heartbeat for the cabinet.
     * @param id The cabinet ID.
     * @return No content.
     */
    @PostMapping("/{id}/heartbeat")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<Void> heartbeat(@PathVariable String id) {
        cabinetService.registerHeartbeat(id);
        return ResponseEntity.ok().build();
    }

    /**
     * Generates a clearance report for the cabinet.
     * @param id The cabinet ID.
     * @return The clearance report.
     */
    @GetMapping("/{id}/clearance-report")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<ClearanceReportDTO> clearanceReport(@PathVariable String id) {
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();
        return ResponseEntity.ok(cabinetService.generateClearanceReport(id, actor, request));
    }

    /**
     * Lists tools currently allocated to the cabinet (exitDate IS NULL).
     * @param id The cabinet ID.
     * @return List of tools in the cabinet.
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
