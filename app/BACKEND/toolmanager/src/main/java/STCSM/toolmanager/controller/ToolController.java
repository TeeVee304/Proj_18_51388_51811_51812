// ToolController.java
package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.service.ToolService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/tools")
public class ToolController {

    private final ToolService toolService;

    public ToolController(ToolService toolService) {
        this.toolService = toolService;
    }

    @GetMapping
    public List<Tool> getAll() {
        return toolService.getAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Tool> getById(@PathVariable String id) {
        try {
            return ResponseEntity.ok(toolService.getById(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public Tool create(@RequestBody Tool tool) {
        return toolService.create(tool);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Tool> update(@PathVariable String id, @RequestBody Tool updated) {
        try {
            return ResponseEntity.ok(toolService.update(id, updated));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        try {
            toolService.delete(id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}
