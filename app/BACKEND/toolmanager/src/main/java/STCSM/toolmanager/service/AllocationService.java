package STCSM.toolmanager.service;

import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.AllocationID;
import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.AllocationRepository;
import STCSM.toolmanager.repository.CabinetRepository;
import STCSM.toolmanager.repository.ToolRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AllocationService {

    private final AllocationRepository allocationRepo;
    private final ToolRepository toolRepo;
    private final CabinetRepository cabinetRepo;

    @Transactional
    public Allocation allocate(String toolId, String cabinetId) {
        Tool tool = toolRepo.findById(toolId)
                .orElseThrow(() -> new EntityNotFoundException("Tool not found: " + toolId));

        Cabinet cabinet = cabinetRepo.findById(cabinetId)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found: " + cabinetId));

        if (allocationRepo.findActiveAllocationByToolId(toolId).isPresent()) {
            throw new IllegalStateException("Tool is already allocated to a cabinet");
        }

        AllocationID id = new AllocationID();
        id.setToolId(toolId);
        id.setCabinetId(cabinetId);
        id.setEntryDate(LocalDateTime.now());

        Allocation allocation = new Allocation();
        allocation.setId(id);
        allocation.setTool(tool);
        allocation.setCabinet(cabinet);

        return allocationRepo.save(allocation);
    }

    public List<Tool> getToolsInCabinet(String cabinetId) {
        if (!cabinetRepo.existsById(cabinetId)) {
            throw new EntityNotFoundException("Cabinet not found: " + cabinetId);
        }

        List<Allocation> active = allocationRepo.findActiveAllocationsByCabinetId(cabinetId);
        return active.stream().map(Allocation::getTool).toList();
    }

    @Transactional
    public void deallocate(String toolId, String cabinetId) {
        Allocation allocation = allocationRepo.findActiveAllocationByToolId(toolId)
                .orElseThrow(() -> new EntityNotFoundException("Active allocation not found for tool: " + toolId));

        if (!allocation.getId().getCabinetId().equals(cabinetId)) {
            throw new IllegalStateException("Tool is not allocated to cabinet: " + cabinetId);
        }

        allocation.setExitDate(LocalDateTime.now());
        allocationRepo.save(allocation);
    }
}
