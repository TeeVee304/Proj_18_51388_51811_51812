
package STCSM.toolmanager.controller;

import STCSM.toolmanager.dto.CreateToolRequest;
import STCSM.toolmanager.dto.ToolDTO;
import STCSM.toolmanager.dto.UpdateToolRequest;
import STCSM.toolmanager.model.Tool;
import STCSM.toolmanager.service.ToolService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
    public List<ToolDTO> getAll() {
        return toolService.getAll().stream().map(ToolDTO::from).toList();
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
    public ResponseEntity<ToolDTO> getById(@PathVariable String id) {
        return ResponseEntity.ok(ToolDTO.from(toolService.getById(id)));
    }


    /**
     * Creates a new tool.
     * Accessible by SUPERVISOR and ADMIN roles.
     *
     * @param toolReq the creation payload
     * @return the created tool
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<ToolDTO> create(@Valid @RequestBody CreateToolRequest toolReq) {
        Tool saved = toolService.create(toolReq);
        return ResponseEntity.status(HttpStatus.CREATED).body(ToolDTO.from(saved));
    }


    /**
     * Updates an existing tool's description.
     * Accessible by SUPERVISOR and ADMIN roles.
     *
     * @param id the ID of the tool to update
     * @param updatedReq the updated tool data
     * @return a ResponseEntity containing the updated tool
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<ToolDTO> update(@PathVariable String id, @Valid @RequestBody UpdateToolRequest updatedReq) {
        return ResponseEntity.ok(ToolDTO.from(toolService.update(id, updatedReq)));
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
