package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.model.Allocation;
import STCSM.toolmanager.model.AllocationID;
import STCSM.toolmanager.model.Cabinet;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.AllocationRepository;
import STCSM.toolmanager.repository.CabinetRepository;
import STCSM.toolmanager.repository.ToolRepository;
import STCSM.toolmanager.infrastructure.JsonPayloadSerializer;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Service for managing tool allocations to cabinets. */
@Service
@RequiredArgsConstructor
public class AllocationService {

    private final AllocationRepository allocationRepository;
    private final ToolRepository toolRepository;
    private final CabinetRepository cabinetRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final OutboxService outboxService;
    private final JsonPayloadSerializer jsonPayloadSerializer;
    private final org.springframework.messaging.simp.SimpMessagingTemplate messagingTemplate;

    private record AllocationPayload(String toolId, String cabinetId, LocalDateTime entryDate, LocalDateTime exitDate) {}

    /** Allocates a tool to a cabinet. */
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
        outboxService.append(new AdminActionEvent(
                "TOOL_ALLOCATED", "Allocation",
                toolId + "@" + cabinetId,
                jsonPayloadSerializer.serialize(new AllocationPayload(toolId, cabinetId, id.getEntryDate(), null)),
                "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "TOOL_ALLOCATED");
        return saved;
    }

    /** Retrieves the tools currently allocated to a cabinet. */
    public List<Tool> getToolsInCabinet(String cabinetId) {
        if (!cabinetRepository.existsById(cabinetId)) {
            throw new EntityNotFoundException("Cabinet not found: " + cabinetId);
        }

        List<Allocation> active = allocationRepository.findActiveAllocationsByCabinetId(cabinetId);
        return active.stream().map(Allocation::getTool).toList();
    }

    /** Removes the allocation of a tool from a cabinet. */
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

        outboxService.append(new AdminActionEvent(
                "TOOL_DEALLOCATED", "Allocation",
                toolId + "@" + cabinetId,
                jsonPayloadSerializer.serialize(new AllocationPayload(toolId, cabinetId, allocation.getId().getEntryDate(), exitDate)),
                "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "TOOL_DEALLOCATED");
    }
}
