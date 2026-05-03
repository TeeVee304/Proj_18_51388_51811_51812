package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Shift;
import STCSM.toolmanager.repository.ShiftRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/shifts")
public class ShiftController {

    private final ShiftRepository repo;

    public ShiftController(ShiftRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Shift> getAll() {
        return repo.findAll();
    }

    @PostMapping
    public Shift create(@RequestBody Shift shift) {
        return repo.save(shift);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        if (!repo.existsById(id)) return ResponseEntity.notFound().build();
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}