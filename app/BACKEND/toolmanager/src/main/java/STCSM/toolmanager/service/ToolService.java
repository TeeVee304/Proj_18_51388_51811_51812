package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.aggregate.AggregateConcurrencyException;
import STCSM.toolmanager.cqrs.aggregate.EventSourcedToolRepository;
import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.cqrs.event.ToolRegisteredEvent;
import STCSM.toolmanager.cqrs.handler.ToolCommandExecutor;
import STCSM.toolmanager.dto.CreateToolRequest;
import STCSM.toolmanager.dto.UpdateToolRequest;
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

/**
 * Service encapsulating business rules for tools.
 * Manages tool lifecycle including creation, updates, and deletion.
 */
@Service
@RequiredArgsConstructor
public class ToolService {

    private final ToolRepository toolRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final OutboxService outboxService;
    private final JsonPayloadSerializer jsonPayloadSerializer;
    private final org.springframework.messaging.simp.SimpMessagingTemplate messagingTemplate;
    private final EventSourcedToolRepository toolAggregates;
    private final ToolCommandExecutor toolCommandExecutor;

    /**
     * Internal record representing the payload of a forced-status outbox event.
     */
    private record ForcedStatusPayload(String toolId, String newStatus, String adminId, String reason) {}

    /**
     * Retrieves all tools.
     *
     * @return a list of all tools
     */
    public List<Tool> getAll() {
        return toolRepository.findAll();
    }

    /**
     * Retrieves a tool by its ID.
     *
     * @param id the tool ID
     * @return the Tool entity
     * @throws EntityNotFoundException if the tool is not found
     */
    public Tool getById(String id) {
        return toolRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Tool not found with id: " + id));
    }

    /**
     * Checks if a tool exists.
     *
     * @param id the tool ID
     * @return true if the tool exists, false otherwise
     */
    public boolean exists(String id) {
        return toolRepository.existsById(id);
    }

    /**
     * Creates a new tool, defaults its status to IN_CABINET, and appends a genesis event.
     *
     * @param req the creation request containing tool details
     * @return the saved Tool entity
     * @throws DuplicateToolException if the tool already exists in the event store
     */
    @Transactional
    public Tool create(CreateToolRequest req) {
        Tool tool = new Tool();
        tool.setId(req.id());
        tool.setDescription(req.description());
        tool.setStatus(Tool.ToolStatus.IN_CABINET);
        tool.setLastUpdated(LocalDateTime.now());
        Tool saved = toolRepository.save(tool);

        // Ensure consistency with the event sourcing aggregate by appending a genesis event if it does not exist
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

    /**
     * Updates an existing tool's description.
     *
     * @param id  the tool ID
     * @param req the update request containing the new description
     * @return the saved Tool entity
     * @throws EntityNotFoundException if the tool is not found
     */
    @Transactional
    public Tool update(String id, UpdateToolRequest req) {
        Tool tool = toolRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Tool not found with id: " + id));
        tool.setDescription(req.description());
        Tool saved = toolRepository.save(tool);
        outboxService.append(new AdminActionEvent(
                "TOOL_UPDATED", "Tool", saved.getId(),
                jsonPayloadSerializer.serialize(saved), "system"
        ));
        messagingTemplate.convertAndSend("/topic/updates", "TOOL_UPDATED");
        return saved;
    }

    /**
     * Soft deletes a tool by setting its deletedAt timestamp.
     *
     * @param id the tool ID
     * @throws EntityNotFoundException if the tool is not found
     */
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

    /**
     * Forces a tool's status directly, bypassing the normal withdraw/return event-sourced flow
     * (UC04 - Forcar Transicao de Estado). Retries on optimistic-concurrency conflicts, mirroring
     * CommandHandler's retry strategy for the cabinet-close flow, since a single admin action is
     * not expected to race often but should not fail outright on a rare version conflict.
     *
     * @param id        the tool identifier
     * @param newStatus the status to force
     * @param adminId   the authenticated administrator performing the override
     * @param reason    justification for the override (required, kept for audit)
     * @return the outcome of the operation (APPLIED, NOOP if already in that status, or UNREGISTERED)
     * @throws EntityNotFoundException        if the tool has no event stream
     * @throws AggregateConcurrencyException if version conflicts persist after retries
     */
    public ToolCommandExecutor.Outcome forceStatus(String id, Tool.ToolStatus newStatus, String adminId, String reason) {
        if (!toolAggregates.exists(id)) {
            throw new EntityNotFoundException("Tool not found with id: " + id);
        }
        for (int attempt = 1; ; attempt++) {
            try {
                ToolCommandExecutor.Outcome outcome = toolCommandExecutor.applyForceStatus(id, newStatus, adminId, reason);
                if (outcome == ToolCommandExecutor.Outcome.APPLIED) {
                    outboxService.append(new AdminActionEvent(
                            "TOOL_STATUS_FORCED", "Tool", id,
                            jsonPayloadSerializer.serialize(new ForcedStatusPayload(id, newStatus.name(), adminId, reason)),
                            adminId
                    ));
                    messagingTemplate.convertAndSend("/topic/updates", "TOOL_STATUS_FORCED");
                }
                return outcome;
            } catch (AggregateConcurrencyException e) {
                if (attempt >= 5) {
                    throw e;
                }
                try {
                    Thread.sleep(Math.min(20L * attempt, 200L));
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrupted during OCC backoff", ie);
                }
            }
        }
    }
}
