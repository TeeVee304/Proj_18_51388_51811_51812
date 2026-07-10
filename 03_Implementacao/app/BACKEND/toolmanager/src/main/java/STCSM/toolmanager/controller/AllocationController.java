package STCSM.toolmanager.controller;

import STCSM.toolmanager.service.AllocationService;
import STCSM.toolmanager.dto.AllocationRequestDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


/**
 * Controller handling HTTP requests for allocating and deallocating tools to cabinets.
 */
@RestController
public class AllocationController {

    private final AllocationService allocationService;

    /**
     * Constructs the controller with the required allocation service.
     *
     * @param allocationService the service to handle allocation logic
     */
    public AllocationController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    
    /**
     * Allocates a tool to a cabinet.
     *
     * @param request the allocation details containing toolId and cabinetId
     * @return ResponseEntity with the allocated data or an error message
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
     * Deallocates a tool from a cabinet.
     *
     * @param toolId the ID of the tool to deallocate
     * @param cabinetId the ID of the cabinet from which the tool is removed
     * @return ResponseEntity indicating success or containing an error message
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
