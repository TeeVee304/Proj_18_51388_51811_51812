package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.AllocationId;
import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.AllocationRepository;
import STCSM.toolmanager.repository.CabinetRepository;
import STCSM.toolmanager.repository.ToolRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
public class AllocationController {

    private final AllocationRepository allocationRepo;
    private final ToolRepository toolRepo;
    private final CabinetRepository cabinetRepo;

    public AllocationController(AllocationRepository allocationRepo,
                                ToolRepository toolRepo,
                                CabinetRepository cabinetRepo) {
        this.allocationRepo = allocationRepo;
        this.toolRepo = toolRepo;
        this.cabinetRepo = cabinetRepo;
    }

    /**
     * POST /allocations
     * Body: { "toolId": "TOOL-001", "cabinetId": "A1" }
     * Aloca ferramenta a armário (entryDate = agora).
     */
    @PostMapping("/allocations")
    public ResponseEntity<?> allocate(@RequestBody Map<String, String> body) {
        String toolId    = body.get("toolId");
        String cabinetId = body.get("cabinetId");

        if (toolId == null || cabinetId == null)
            return ResponseEntity.badRequest().body("toolId e cabinetId são obrigatórios");

        Tool tool = toolRepo.findById(toolId).orElse(null);
        if (tool == null) return ResponseEntity.badRequest().body("Tool não encontrada: " + toolId);

        Cabinet cabinet = cabinetRepo.findById(cabinetId).orElse(null);
        if (cabinet == null) return ResponseEntity.badRequest().body("Cabinet não encontrado: " + cabinetId);

        // Verificar se já existe alocação ativa para esta ferramenta
        if (allocationRepo.findActiveAllocationByToolId(toolId).isPresent())
            return ResponseEntity.badRequest().body("Ferramenta já está alocada a um armário");

        AllocationId id = new AllocationId();
        id.setToolId(toolId);
        id.setCabinetId(cabinetId);
        id.setEntryDate(LocalDateTime.now());

        Allocation allocation = new Allocation();
        allocation.setId(id);
        allocation.setTool(tool);
        allocation.setCabinet(cabinet);

        return ResponseEntity.ok(allocationRepo.save(allocation));
    }

    /**
     * GET /cabinets/{id}/tools
     * Lista ferramentas atualmente alocadas ao armário (exitDate IS NULL).
     */
    @GetMapping("/cabinets/{id}/tools")
    public ResponseEntity<?> getToolsInCabinet(@PathVariable String id) {
        if (!cabinetRepo.existsById(id))
            return ResponseEntity.notFound().build();

        List<Allocation> active = allocationRepo.findActiveAllocationsByCabinetId(id);
        List<Tool> tools = active.stream().map(Allocation::getTool).toList();
        return ResponseEntity.ok(tools);
    }

    /**
     * DELETE /allocations/{toolId}/{cabinetId}
     * Encerra alocação ativa (exitDate = agora).
     */
    @DeleteMapping("/allocations/{toolId}/{cabinetId}")
    public ResponseEntity<?> deallocate(@PathVariable String toolId,
                                        @PathVariable String cabinetId) {
        return allocationRepo.findActiveAllocationByToolId(toolId)
                .map(allocation -> {
                    if (!allocation.getId().getCabinetId().equals(cabinetId))
                        return ResponseEntity.badRequest()
                                .<String>body("Ferramenta não está alocada ao armário " + cabinetId);
                    allocation.setExitDate(LocalDateTime.now());
                    allocationRepo.save(allocation);
                    return ResponseEntity.ok().<String>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }
}