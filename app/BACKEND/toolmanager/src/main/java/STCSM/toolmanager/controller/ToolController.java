
package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.service.ToolService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;


/**
 * REST Controller for managing Tool entities.
 * Exposes endpoints for CRUD operations.
 */
@RestController
@RequestMapping("/tools")
public class ToolController {

    private final ToolService toolService;

    /**
     * Constructs a new ToolController.
     *
     * @param toolService the service handling tool operations
     */
    public ToolController(ToolService toolService) {
        this.toolService = toolService;
    }

    
    /**
     * Retrieves all tools.
     * Accessible by TECHNICIAN, SUPERVISOR, and ADMIN roles.
     *
     * @return a list of all tools
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('TECHNICIAN','SUPERVISOR','ADMIN')")
    public List<Tool> getAll() {
        return toolService.getAll();
    }

    
    /**
     * Retrieves a tool by its ID.
     * Accessible by TECHNICIAN, SUPERVISOR, and ADMIN roles.
     *
     * @param id the ID of the tool
     * @return a ResponseEntity containing the tool
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('TECHNICIAN','SUPERVISOR','ADMIN')")
    public ResponseEntity<Tool> getById(@PathVariable String id) {
        return ResponseEntity.ok(toolService.getById(id));
    }

    
    /**
     * Creates a new tool.
     * Accessible by SUPERVISOR and ADMIN roles.
     *
     * @param tool the tool to create
     * @return the created tool
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public Tool create(@RequestBody Tool tool) {
        return toolService.create(tool);
    }

    
    /**
     * Updates an existing tool.
     * Accessible by SUPERVISOR and ADMIN roles.
     *
     * @param id the ID of the tool to update
     * @param updated the updated tool data
     * @return a ResponseEntity containing the updated tool
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<Tool> update(@PathVariable String id, @RequestBody Tool updated) {
        return ResponseEntity.ok(toolService.update(id, updated));
    }

    
    /**
     * Deletes a tool by its ID.
     * Accessible by SUPERVISOR and ADMIN roles.
     *
     * @param id the ID of the tool to delete
     * @return a ResponseEntity with no content upon successful deletion
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        toolService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
