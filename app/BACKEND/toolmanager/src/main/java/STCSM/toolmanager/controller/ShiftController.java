package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Shift;
import STCSM.toolmanager.service.ShiftService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * Controller for managing employee shifts.
 */
@RestController
@RequestMapping("/shifts")
public class ShiftController {

    private final ShiftService shiftService;

    public ShiftController(ShiftService shiftService) {
        this.shiftService = shiftService;
    }

    /**
     * Gets all shifts.
     * @return List of all shifts.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('TECHNICIAN','SUPERVISOR','ADMIN')")
    public List<Shift> getAll() {
        return shiftService.getAll();
    }

    /**
     * Creates a new shift.
     * @param shift The shift to create.
     * @return The created shift.
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public Shift create(@RequestBody Shift shift) {
        return shiftService.create(shift);
    }

    /**
     * Deletes a shift by ID.
     * @param id The shift ID.
     * @return No content.
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('SUPERVISOR','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        shiftService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
