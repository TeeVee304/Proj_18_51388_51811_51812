package STCSM.toolmanager.controller;

import STCSM.toolmanager.service.AllocationService;
import STCSM.toolmanager.dto.AllocationRequestDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Controller for managing tool allocations to cabinets.
 */
@RestController
public class AllocationController {

    private final AllocationService allocationService;

    public AllocationController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    /**
     * Allocates a tool to a cabinet.
     * @param request The allocation request details.
     * @return The allocation details or error response.
     */
    @PostMapping("/allocations")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<?> allocate(@RequestBody AllocationRequestDTO request) {
        if (request.toolId() == null || request.cabinetId() == null)
            return ResponseEntity.badRequest().body("toolId e cabinetId são obrigatórios");

        try {
            return ResponseEntity.ok(allocationService.allocate(request.toolId(), request.cabinetId()));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /**
     * Removes an active allocation for a tool in a cabinet.
     * @param toolId The ID of the tool.
     * @param cabinetId The ID of the cabinet.
     * @return Success or error response.
     */
    @DeleteMapping("/allocations/{toolId}/{cabinetId}")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<?> deallocate(@PathVariable String toolId,
                                        @PathVariable String cabinetId) {
        try {
            allocationService.deallocate(toolId, cabinetId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
