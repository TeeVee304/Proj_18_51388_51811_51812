package STCSM.toolmanager.service;

import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.ToolRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ToolService {

    private final ToolRepository repo;

    public List<Tool> getAll() {
        return repo.findAll();
    }

    public Tool getById(String id) {
        return repo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Tool not found with id: " + id));
    }

    @Transactional
    public Tool create(Tool tool) {
        return repo.save(tool);
    }

    @Transactional
    public Tool update(String id, Tool updated) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Tool not found with id: " + id);
        }
        updated.setId(id);
        return repo.save(updated);
    }

    @Transactional
    public void delete(String id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Tool not found with id: " + id);
        }
        repo.deleteById(id);
    }
}
