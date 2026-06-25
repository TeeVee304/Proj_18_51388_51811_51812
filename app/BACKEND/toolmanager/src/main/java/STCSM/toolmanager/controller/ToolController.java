// ToolController.java
package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.service.ToolService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
    @PreAuthorize("hasAnyRole('TECHNICIAN','SUPERVISOR','ADMIN')")
    public List<Tool> getAll() {
        return toolService.getAll();
    }

    /**
     * Gets a tool by ID.
     * @param id The tool ID.
     * @return The tool data.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('TECHNICIAN','SUPERVISOR','ADMIN')")
    public ResponseEntity<Tool> getById(@PathVariable String id) {
        return ResponseEntity.ok(toolService.getById(id));
    }

    /**
     * Creates a new tool.
     * @param tool The tool to create.
     * @return The created tool.
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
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
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<Tool> update(@PathVariable String id, @RequestBody Tool updated) {
        return ResponseEntity.ok(toolService.update(id, updated));
    }

    /**
     * Deletes a tool by ID.
     * @param id The tool ID.
     * @return No content.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        toolService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
