package STCSM.toolmanager.controller;

import STCSM.toolmanager.dto.EmployeeDTO;
import STCSM.toolmanager.dto.CreateEmployeeRequest;
import STCSM.toolmanager.dto.UpdateEmployeeRequest;
import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controller for managing employees.
 */
@RestController
@RequestMapping("/employees")
@PreAuthorize("hasRole('ADMIN')")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    /**
     * Gets all employees.
     * @return List of all employees.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public List<EmployeeDTO> getAll() { 
        return employeeService.getAll().stream().map(EmployeeDTO::from).toList(); 
    }

    /**
     * Gets an employee by ID.
     * @param id The employee ID.
     * @return The employee data.
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<EmployeeDTO> getById(@PathVariable String id) {
        try {
            return ResponseEntity.ok(EmployeeDTO.from(employeeService.getById(id)));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Creates a new employee.
     * @param employeeReq The employee creation request.
     * @return The created employee.
     */
    @PostMapping
    public ResponseEntity<EmployeeDTO> create(@Valid @RequestBody CreateEmployeeRequest employeeReq) {
        Employee employee = employeeService.create(employeeReq);
        return ResponseEntity.status(HttpStatus.CREATED).body(EmployeeDTO.from(employee));
    }

    /**
     * Updates an existing employee.
     * @param id The employee ID.
     * @param updatedReq The employee update request.
     * @return The updated employee.
     */
    @PutMapping("/{id}")
    public ResponseEntity<EmployeeDTO> update(@PathVariable String id, @Valid @RequestBody UpdateEmployeeRequest updatedReq) {
        try {
            Employee employee = employeeService.update(id, updatedReq);
            return ResponseEntity.ok(EmployeeDTO.from(employee));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Deletes an employee.
     * @param id The employee ID.
     * @return No content.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        try {
            employeeService.delete(id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Checks exit clearance for an employee.
     * @param id The employee ID.
     * @return The exit clearance status.
     */
    @GetMapping("/{id}/exit-clearance")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<?> exitClearance(@PathVariable String id) {
        try {
            return ResponseEntity.ok(employeeService.checkExitClearance(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}
