package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Collaborator;
import STCSM.toolmanager.repository.CollaboratorRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/collaborators")
public class CollaboratorController {

    private final CollaboratorRepository repo;

    public CollaboratorController(CollaboratorRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Collaborator> getAll() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Collaborator> getById(@PathVariable String id) {
        return repo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Collaborator create(@RequestBody Collaborator collaborator) {
        return repo.save(collaborator);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Collaborator> update(@PathVariable String id, @RequestBody Collaborator updated) {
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