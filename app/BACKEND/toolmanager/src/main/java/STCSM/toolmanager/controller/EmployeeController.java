package STCSM.toolmanager.controller;

import STCSM.toolmanager.dto.EmployeeDTO;
import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.service.EmployeeService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST responsável pela gestão de Empregados (Técnicos e Admins).
 * <p>
 * Disponibiliza endpoints CRUD protegidos para o registo e listagem de recursos humanos
 * elegíveis para interagir com os armários inteligentes.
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
     * Obtém a listagem integral de empregados filtrada em DTOs para omissão de passwords.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public List<EmployeeDTO> getAll() { 
        return employeeService.getAll().stream().map(EmployeeDTO::from).toList(); 
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'TECHNICIAN')")
    public ResponseEntity<EmployeeDTO> getById(@PathVariable String id) {
        try {
            return ResponseEntity.ok(EmployeeDTO.from(employeeService.getById(id)));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public EmployeeDTO create(@RequestBody Employee employee) {
        return EmployeeDTO.from(employeeService.create(employee));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmployeeDTO> update(@PathVariable String id, @RequestBody Employee updated) {
        try {
            return ResponseEntity.ok(EmployeeDTO.from(employeeService.update(id, updated)));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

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
     * GET /employees/{id}/exit-clearance
     * Verifica se o técnico tem ferramentas por devolver.
     * canExit:false bloqueia a saída do hangar.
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
