
package STCSM.toolmanager.controller;

import STCSM.toolmanager.dto.AllocationDTO;
import STCSM.toolmanager.dto.CreateToolRequest;
import STCSM.toolmanager.dto.ForceStatusRequest;
import STCSM.toolmanager.dto.ToolDTO;
import STCSM.toolmanager.dto.UpdateToolRequest;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.service.AllocationService;
import STCSM.toolmanager.service.ToolService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.List;


/**
 * REST Controller for managing Tool entities.
 * Exposes endpoints for CRUD operations.
 */
@RestController
@RequestMapping("/tools")
public class ToolController {

    private final ToolService toolService;
    private final AllocationService allocationService;

    /**
     * Constructs a new ToolController.
     *
     * @param toolService       the service handling tool operations
     * @param allocationService the service handling tool allocation queries
     */
    public ToolController(ToolService toolService, AllocationService allocationService) {
        this.toolService = toolService;
        this.allocationService = allocationService;
    }

    
    /**
     * Retrieves all tools.
     * Accessible by TECHNICIAN, SUPERVISOR, and ADMIN roles.
     *
     * @return a list of all tools
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('TECHNICIAN','SUPERVISOR','ADMIN')")
    public List<ToolDTO> getAll() {
        return toolService.getAll().stream().map(ToolDTO::from).toList();
    }


    /**
     * Retrieves a tool by its ID.
     * Accessible by TECHNICIAN, SUPERVISOR, and ADMIN roles.
     *
     * @param id the ID of the tool
     * @return a ResponseEntity containing the tool
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('TECHNICIAN','SUPERVISOR','ADMIN')")
    public ResponseEntity<ToolDTO> getById(@PathVariable String id) {
        return ResponseEntity.ok(ToolDTO.from(toolService.getById(id)));
    }


    /**
     * Creates a new tool.
     * Accessible by SUPERVISOR and ADMIN roles.
     *
     * @param toolReq the creation payload
     * @return the created tool
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<ToolDTO> create(@Valid @RequestBody CreateToolRequest toolReq) {
        Tool saved = toolService.create(toolReq);
        return ResponseEntity.status(HttpStatus.CREATED).body(ToolDTO.from(saved));
    }


    /**
     * Updates an existing tool's description.
     * Accessible by SUPERVISOR and ADMIN roles.
     *
     * @param id the ID of the tool to update
     * @param updatedReq the updated tool data
     * @return a ResponseEntity containing the updated tool
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<ToolDTO> update(@PathVariable String id, @Valid @RequestBody UpdateToolRequest updatedReq) {
        return ResponseEntity.ok(ToolDTO.from(toolService.update(id, updatedReq)));
    }

    
    /**
     * Deletes a tool by its ID.
     * Accessible by SUPERVISOR and ADMIN roles.
     *
     * @param id the ID of the tool to delete
     * @return a ResponseEntity with no content upon successful deletion
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        toolService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Forces a tool's status directly, bypassing the normal withdraw/return event-sourced flow
     * (UC04 - Forcar Transicao de Estado). Accessible by SUPERVISOR and ADMIN roles: this is a
     * safety override that bypasses the invariant that only the cabinet hardware decides a
     * tool's status, so it is restricted to the same roles that already manage tools, and the
     * mandatory {@code reason} field keeps every override auditable.
     * Like the cabinet close-event endpoint, this is processed asynchronously: the read model
     * (and this tool's {@code currentStatus}) converges shortly after, not within this request.
     *
     * @param id  the ID of the tool
     * @param req the requested new status and a mandatory reason for the audit trail
     * @return a ResponseEntity acknowledging the request for processing
     */
    @PutMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<String> forceStatus(@PathVariable String id, @Valid @RequestBody ForceStatusRequest req) {
        Tool.ToolStatus newStatus = Tool.ToolStatus.valueOf(req.newStatus());
        String adminId = SecurityContextHolder.getContext().getAuthentication().getName();
        toolService.forceStatus(id, newStatus, adminId, req.reason());
        return ResponseEntity.accepted()
                .body("Forced status update for tool " + id + " to " + newStatus + " accepted for processing.");
    }

    /**
     * Retrieves a tool's current active allocation (UC07 - Consultar Alocacao de Ferramenta).
     * Accessible by TECHNICIAN, SUPERVISOR, and ADMIN roles, same as the other tool reads.
     *
     * @param id the ID of the tool
     * @return a ResponseEntity containing the active allocation, or 404 if the tool is not
     *         currently allocated to any cabinet
     */
    @GetMapping("/{id}/allocation")
    @PreAuthorize("hasAnyRole('TECHNICIAN','SUPERVISOR','ADMIN')")
    public ResponseEntity<AllocationDTO> getAllocation(@PathVariable String id) {
        return allocationService.findActiveAllocation(id)
                .map(a -> ResponseEntity.ok(AllocationDTO.from(a)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
