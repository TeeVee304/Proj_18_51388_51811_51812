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
import java.util.Optional;


/**
 * Service encapsulating business rules for tool allocations.
 * Manages the allocation and deallocation of tools to and from cabinets.
 */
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

    /**
     * Internal record representing the payload of an allocation outbox event.
     */
    private record AllocationPayload(String toolId, String cabinetId, LocalDateTime entryDate, LocalDateTime exitDate) {}

    /**
     * Allocates a tool to a specific cabinet.
     * Ensures the tool is not already allocated before proceeding.
     *
     * @param toolId    the ID of the tool to allocate
     * @param cabinetId the ID of the cabinet
     * @return the saved Allocation entity
     * @throws EntityNotFoundException if the tool or cabinet is not found
     * @throws IllegalStateException   if the tool is already allocated
     */
    @Transactional
    public Allocation allocate(String toolId, String cabinetId) {
        Tool tool = toolRepository.findById(toolId)
                .orElseThrow(() -> new EntityNotFoundException("Tool not found: " + toolId));

        Cabinet cabinet = cabinetRepository.findById(cabinetId)
                .orElseThrow(() -> new EntityNotFoundException("Cabinet not found: " + cabinetId));

        if (allocationRepository.findActiveAllocationByToolId(toolId).isPresent()) {
            throw new IllegalStateException("Tool is already allocated to a cabinet");
        }

        // Initialize the composite ID for the new allocation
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

    /**
     * Retrieves a list of all tools currently allocated to a specific cabinet.
     *
     * @param cabinetId the ID of the cabinet
     * @return a list of active tools in the cabinet
     * @throws EntityNotFoundException if the cabinet is not found
     */
    public List<Tool> getToolsInCabinet(String cabinetId) {
        if (!cabinetRepository.existsById(cabinetId)) {
            throw new EntityNotFoundException("Cabinet not found: " + cabinetId);
        }

        List<Allocation> active = allocationRepository.findActiveAllocationsByCabinetId(cabinetId);
        return active.stream().map(Allocation::getTool).toList();
    }

    /**
     * Finds the current active allocation of a tool, if any (UC07 - Consultar Alocacao de
     * Ferramenta). Simply exposes the existing repository query; empty means the tool is not
     * currently allocated to any cabinet.
     *
     * @param toolId the ID of the tool
     * @return the active allocation, or empty if none exists
     */
    public Optional<Allocation> findActiveAllocation(String toolId) {
        return allocationRepository.findActiveAllocationByToolId(toolId);
    }

    /**
     * Deallocates a tool from a specific cabinet by setting its exit date.
     *
     * @param toolId    the ID of the tool to deallocate
     * @param cabinetId the ID of the cabinet
     * @throws EntityNotFoundException if no active allocation is found for the tool
     * @throws IllegalStateException   if the tool is allocated to a different cabinet
     */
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
