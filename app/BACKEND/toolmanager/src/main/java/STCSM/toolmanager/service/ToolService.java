package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.aggregate.AggregateConcurrencyException;
import STCSM.toolmanager.cqrs.aggregate.EventSourcedToolRepository;
import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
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
    private final OutboxService outboxService;
    private final JsonPayloadSerializer jsonPayloadSerializer;
    private final org.springframework.messaging.simp.SimpMessagingTemplate messagingTemplate;
    private final EventSourcedToolRepository toolAggregates;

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

    /**
     * Creates a new tool.
     * <p>
     * The read-model row is written synchronously (so the API is read-your-write
     * consistent), and a genesis {@link ToolRegisteredEvent} is appended to the
     * Event Store in the same transaction so the tool can later be reconstructed
     * by a projection rebuild. Both writes target the same database, so the
     * dual write is atomic.
     */
    @Transactional
    public Tool create(Tool tool) {
        if (tool.getStatus() == null) {
            tool.setStatus(Tool.ToolStatus.IN_CABINET);
        }
        if (tool.getLastUpdated() == null) {
            tool.setLastUpdated(LocalDateTime.now());
        }
        Tool saved = toolRepository.save(tool);

        // Genesis fact: do not publish (the row already exists); replay-only.
        // A concurrent create of the same id collides on version 1 — surface it
        // as a duplicate (409) rather than a retryable conflict.
        if (!toolAggregates.exists(saved.getId())) {
            try {
                toolAggregates.appendGenesis(new ToolRegisteredEvent(
                        saved.getId(),
                        saved.getDescription(),
                        saved.getStatus().name(),
                        saved.getLastUpdated()
                ));
            } catch (AggregateConcurrencyException e) {
                throw new DuplicateToolException(saved.getId());
            }
        }

        outboxService.append(new AdminActionEvent(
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
        outboxService.append(new AdminActionEvent(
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
        outboxService.append(new AdminActionEvent(
                "TOOL_DELETED", "Tool", id,
                jsonPayloadSerializer.serialize(tool), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "TOOL_DELETED");
    }
}
