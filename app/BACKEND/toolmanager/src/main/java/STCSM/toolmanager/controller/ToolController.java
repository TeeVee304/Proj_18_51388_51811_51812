// ToolController.java
package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.service.ToolService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * Controller for managing tools.
 */
@RestController
@RequestMapping("/tools")
public class ToolController {

    private final ToolService toolService;

    public ToolController(ToolService toolService) {
        this.toolService = toolService;
    }

    /**
     * Gets all tools.
     * @return List of all tools.
     */
    @GetMapping
    public List<Tool> getAll() {
        return toolService.getAll();
    }

    /**
     * Gets a tool by ID.
     * @param id The tool ID.
     * @return The tool data.
     */
    @GetMapping("/{id}")
    public ResponseEntity<Tool> getById(@PathVariable String id) {
        try {
            return ResponseEntity.ok(toolService.getById(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Creates a new tool.
     * @param tool The tool to create.
     * @return The created tool.
     */
    @PostMapping
    public Tool create(@RequestBody Tool tool) {
        return toolService.create(tool);
    }

    /**
     * Updates an existing tool.
     * @param id The tool ID.
     * @param updated The updated tool data.
     * @return The updated tool.
     */
    @PutMapping("/{id}")
    public ResponseEntity<Tool> update(@PathVariable String id, @RequestBody Tool updated) {
        try {
            return ResponseEntity.ok(toolService.update(id, updated));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Deletes a tool by ID.
     * @param id The tool ID.
     * @return No content.
     */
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
