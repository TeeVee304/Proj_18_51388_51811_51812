package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.ToolRepository;
import STCSM.toolmanager.infrastructure.JsonPayloadSerializer;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/** Service for managing tools. */
@Service
@RequiredArgsConstructor
public class ToolService {

    private final ToolRepository toolRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final JsonPayloadSerializer jsonPayloadSerializer;
    private final org.springframework.messaging.simp.SimpMessagingTemplate messagingTemplate;

    /** Retrieves all tools. */
    public List<Tool> getAll() {
        return toolRepository.findAll();
    }

    /** Retrieves a tool by ID. */
    public Tool getById(String id) {
        return toolRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Tool not found with id: " + id));
    }

    /** Checks if a tool exists by ID. */
    public boolean exists(String id) {
        return toolRepository.existsById(id);
    }

    /** Creates a new tool. */
    @Transactional
    public Tool create(Tool tool) {
        Tool saved = toolRepository.save(tool);
        eventPublisher.publishEvent(new AdminActionEvent(
                "TOOL_CREATED", "Tool", saved.getId(),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "TOOL_CREATED");
        return saved;
    }

    /** Updates an existing tool. */
    @Transactional
    public Tool update(String id, Tool updated) {
        if (!toolRepository.existsById(id)) {
            throw new EntityNotFoundException("Tool not found with id: " + id);
        }
        updated.setId(id);
        Tool saved = toolRepository.save(updated);
        eventPublisher.publishEvent(new AdminActionEvent(
                "TOOL_UPDATED", "Tool", saved.getId(),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "TOOL_UPDATED");
        return saved;
    }

    /** Marks a tool as deleted (soft delete). */
    @Transactional
    public void delete(String id) {
        Tool tool = toolRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Tool not found with id: " + id));
        tool.setDeletedAt(LocalDateTime.now());
        toolRepository.save(tool);
        eventPublisher.publishEvent(new AdminActionEvent(
                "TOOL_DELETED", "Tool", id,
                jsonPayloadSerializer.serialize(tool), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "TOOL_DELETED");
    }
}
