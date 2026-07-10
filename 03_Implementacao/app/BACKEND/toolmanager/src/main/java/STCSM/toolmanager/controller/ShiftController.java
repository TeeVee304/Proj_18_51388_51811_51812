package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Shift;
import STCSM.toolmanager.service.ShiftService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;


/**
 * REST Controller for managing Shift entities.
 * Exposes endpoints for retrieving, creating, and deleting shifts.
 */
@RestController
@RequestMapping("/shifts")
public class ShiftController {

    private final ShiftService shiftService;

    /**
     * Constructs a new ShiftController.
     *
     * @param shiftService the service handling shift operations
     */
    public ShiftController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    
    /**
     * Retrieves all shifts.
     * Accessible by TECHNICIAN, SUPERVISOR, and ADMIN roles.
     *
     * @return a list of all shifts
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('TECHNICIAN','SUPERVISOR','ADMIN')")
    public List<Shift> getAll() {
        return shiftService.getAll();
    }

    
    /**
     * Creates a new shift.
     * Accessible by SUPERVISOR and ADMIN roles.
     *
     * @param shift the shift to create
     * @return the created shift
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public Shift create(@Valid @RequestBody Shift shift) {
        return shiftService.create(shift);
    }

    
    /**
     * Deletes a shift by its ID.
     * Accessible by SUPERVISOR and ADMIN roles.
     *
     * @param id the ID of the shift to delete
     * @return a ResponseEntity with no content upon successful deletion
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        shiftService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
