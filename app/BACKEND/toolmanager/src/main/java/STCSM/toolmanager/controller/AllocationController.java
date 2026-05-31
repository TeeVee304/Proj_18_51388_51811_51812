package STCSM.toolmanager.controller;

import STCSM.toolmanager.service.AllocationService;
import STCSM.toolmanager.dto.AllocationRequestDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class AllocationController {

    private final AllocationService allocationService;

    public AllocationController(AllocationService allocationService) {
        this.allocationService = allocationService;
    }

    /**
     * POST /allocations
     * Body: { "toolId": "TOOL-001", "cabinetId": "A1" }
     * Aloca ferramenta a armário (entryDate = agora).
     */
    @PostMapping("/allocations")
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
     * DELETE /allocations/{toolId}/{cabinetId}
     * Encerra alocação ativa (exitDate = agora).
     */
    @DeleteMapping("/allocations/{toolId}/{cabinetId}")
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
