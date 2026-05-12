package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.model.Tool;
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
public class ToolService {

    private final ToolRepository toolRepository;
    private final ApplicationEventPublisher eventPublisher;

    public List<Tool> getAll() {
        return toolRepository.findAll();
    }

    public Tool getById(String id) {
        return toolRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Tool not found with id: " + id));
    }

    @Transactional
    public Tool create(Tool tool) {
        Tool saved = toolRepository.save(tool);
        eventPublisher.publishEvent(new AdminActionEvent(
                "TOOL_CREATED", "Tool", saved.getId(),
                toPayload(saved), "system"
        ));
        return saved;
    }

    @Transactional
    public Tool update(String id, Tool updated) {
        if (!toolRepository.existsById(id)) {
            throw new EntityNotFoundException("Tool not found with id: " + id);
        }
        updated.setId(id);
        Tool saved = toolRepository.save(updated);
        eventPublisher.publishEvent(new AdminActionEvent(
                "TOOL_UPDATED", "Tool", saved.getId(),
                toPayload(saved), "system"
        ));
        return saved;
    }

    /**
     * Soft delete: marca a ferramenta como eliminada sem remover o registo da base de dados.
     * Preserva a integridade referencial de empréstimos históricos (Loan).
     */
    @Transactional
    public void delete(String id) {
        Tool tool = toolRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Tool not found with id: " + id));
        tool.setDeletedAt(LocalDateTime.now());
        toolRepository.save(tool);
        eventPublisher.publishEvent(new AdminActionEvent(
                "TOOL_DELETED", "Tool", id,
                toPayload(tool), "system"
        ));
    }

    // --- Helpers ---

    private String toPayload(Tool t) {
        return String.format(
                "{\"id\":\"%s\",\"description\":\"%s\",\"status\":\"%s\",\"lastUpdated\":\"%s\"}",
                t.getId(), t.getDescription(), t.getStatus(), t.getLastUpdated()
        );
    }
}
