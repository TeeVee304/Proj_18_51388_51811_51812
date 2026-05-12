package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.AllocationID;
import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.AllocationRepository;
import STCSM.toolmanager.repository.CabinetRepository;
import STCSM.toolmanager.repository.ToolRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AllocationService {

    private final AllocationRepository allocationRepository;
    private final ToolRepository toolRepository;
    private final CabinetRepository cabinetRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Allocation allocate(String toolId, String cabinetId) {
        Tool tool = toolRepository.findById(toolId)
                .orElseThrow(() -> new EntityNotFoundException("Tool not found: " + toolId));

        Cabinet cabinet = cabinetRepository.findById(cabinetId)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found: " + cabinetId));

        if (allocationRepository.findActiveAllocationByToolId(toolId).isPresent()) {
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

        Allocation saved = allocationRepository.save(allocation);
        eventPublisher.publishEvent(new AdminActionEvent(
                "TOOL_ALLOCATED", "Allocation",
                toolId + "@" + cabinetId,
                toPayload(toolId, cabinetId, id.getEntryDate(), null),
                "system"
        ));
        return saved;
    }

    public List<Tool> getToolsInCabinet(String cabinetId) {
        if (!cabinetRepository.existsById(cabinetId)) {
            throw new EntityNotFoundException("Cabinet not found: " + cabinetId);
        }

        List<Allocation> active = allocationRepository.findActiveAllocationsByCabinetId(cabinetId);
        return active.stream().map(Allocation::getTool).toList();
    }

    @Transactional
    public void deallocate(String toolId, String cabinetId) {
        Allocation allocation = allocationRepository.findActiveAllocationByToolId(toolId)
                .orElseThrow(() -> new EntityNotFoundException("Active allocation not found for tool: " + toolId));

        if (!allocation.getId().getCabinetId().equals(cabinetId)) {
            throw new IllegalStateException("Tool is not allocated to cabinet: " + cabinetId);
        }

        LocalDateTime exitDate = LocalDateTime.now();
        allocation.setExitDate(exitDate);
        allocationRepository.save(allocation);

        eventPublisher.publishEvent(new AdminActionEvent(
                "TOOL_DEALLOCATED", "Allocation",
                toolId + "@" + cabinetId,
                toPayload(toolId, cabinetId, allocation.getId().getEntryDate(), exitDate),
                "system"
        ));
    }

    // --- Helpers ---

    private String toPayload(String toolId, String cabinetId, LocalDateTime entryDate, LocalDateTime exitDate) {
        String exitStr = exitDate != null ? "\"" + exitDate + "\"" : "null";
        return String.format(
                "{\"toolId\":\"%s\",\"cabinetId\":\"%s\",\"entryDate\":\"%s\",\"exitDate\":%s}",
                toolId, cabinetId, entryDate, exitStr
        );
    }
}
