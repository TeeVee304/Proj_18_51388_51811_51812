package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.repository.ToolRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * RBAC:
 *  GET  /tools, /tools/{id}  → SUPERVISOR (read)
 *  POST, PUT, DELETE         → SUPERVISOR (write)
 *
 * TECHNICIANs never call this controller directly.
 * Their tool interactions happen via cabinet close events.
 */
@RestController
@RequestMapping("/tools")
@PreAuthorize("hasRole('SUPERVISOR')")  // All endpoints require SUPERVISOR
public class ToolController {

    private final ToolRepository repo;

    public ToolController(ToolRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Tool> getAll() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Tool> getById(@PathVariable String id) {
        return repo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Tool create(@RequestBody Tool tool) {
        return repo.save(tool);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Tool> update(@PathVariable String id, @RequestBody Tool updated) {
        if (!repo.existsById(id)) return ResponseEntity.notFound().build();
        updated.setId(id);
        return ResponseEntity.ok(repo.save(updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        if (!repo.existsById(id)) return ResponseEntity.notFound().build();
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}