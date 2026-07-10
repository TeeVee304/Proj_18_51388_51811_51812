package STCSM.toolmanager.controller;

import STCSM.toolmanager.dto.EmployeeDTO;
import STCSM.toolmanager.dto.CreateEmployeeRequest;
import STCSM.toolmanager.dto.UpdateEmployeeRequest;
import STCSM.toolmanager.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;


/**
 * Controller exposing endpoints for employee management and operations.
 */
@RestController
@RequestMapping("/employees")
@PreAuthorize("hasRole('ADMIN')")
public class EmployeeController {

    private final EmployeeService employeeService;

    /**
     * Constructs the employee controller.
     *
     * @param employeeService service handling employee operations
     */
    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }


    /**
     * Retrieves all employees.
     *
     * @return list of employee data
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'TECHNICIAN')")
    public List<EmployeeDTO> getAll() {
        return employeeService.getAll().stream().map(EmployeeDTO::from).toList();
    }


    /**
     * Retrieves a specific employee by ID.
     *
     * @param id employee identifier
     * @return the employee data
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'TECHNICIAN')")
    public ResponseEntity<EmployeeDTO> getById(@PathVariable String id) {
        return ResponseEntity.ok(EmployeeDTO.from(employeeService.getById(id)));
    }


    /**
     * Creates a new employee.
     *
     * @param employeeReq employee creation payload
     * @return the created employee
     */
    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody CreateEmployeeRequest employeeReq) {
        EmployeeService.EmployeeCreationResult result = employeeService.create(employeeReq);
        /**
         * The one-time temporary password is returned in the body (and mirrored in
         * the X-Temporary-Password header for API/Swagger clients). The admin must
         * relay it to the new employee, who is forced to change it on first login.
         */
        return ResponseEntity.status(HttpStatus.CREATED)
                .header("X-Temporary-Password", result.temporaryPassword())
                .body(Map.of(
                        "employee", EmployeeDTO.from(result.employee()),
                        "temporaryPassword", result.temporaryPassword()
                ));
    }


    /**
     * Updates an existing employee.
     *
     * @param id         employee identifier
     * @param updatedReq update payload
     * @return the updated employee data
     */
    @PutMapping("/{id}")
    public ResponseEntity<EmployeeDTO> update(@PathVariable String id, @Valid @RequestBody UpdateEmployeeRequest updatedReq) {
        return ResponseEntity.ok(EmployeeDTO.from(employeeService.update(id, updatedReq)));
    }


    /**
     * Deletes an employee by ID.
     *
     * @param id employee identifier
     * @return HTTP 204 No Content
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        employeeService.delete(id);
        return ResponseEntity.noContent().build();
    }


    /**
     * Validates if an employee can exit the premises.
     * Checks if all loaned tools are properly returned.
     *
     * @param id employee identifier
     * @return exit clearance status and any pending tool references
     */
    @GetMapping("/{id}/exit-clearance")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPERVISOR', 'TECHNICIAN')")
    public ResponseEntity<?> exitClearance(@PathVariable String id) {
        return ResponseEntity.ok(employeeService.checkExitClearance(id));
    }
}