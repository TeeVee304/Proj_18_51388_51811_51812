package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Employee;
import STCSM.toolmanager.service.EmployeeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST responsável pela gestão de Empregados (Técnicos e Admins).
 * <p>
 * Disponibiliza endpoints CRUD básicos para o registo e listagem de recursos humanos
 * elegíveis para interagir com os armários inteligentes.
 */
@RestController
@RequestMapping("/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    /**
     * Obtém a listagem integral de empregados ativos e inativos no sistema.
     *
     * @return Lista contendo todos os registos {@link Employee}.
     */
    @GetMapping
    public List<Employee> getAll() { 
        return employeeService.getAll(); 
    }

    @GetMapping("/{id}")
    public ResponseEntity<Employee> getById(@PathVariable String id) {
        try {
            return ResponseEntity.ok(employeeService.getById(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public Employee create(@RequestBody Employee employee) {
        return employeeService.create(employee);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Employee> update(@PathVariable String id, @RequestBody Employee updated) {
        try {
            return ResponseEntity.ok(employeeService.update(id, updated));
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
    public ResponseEntity<?> exitClearance(@PathVariable String id) {
        try {
            return ResponseEntity.ok(employeeService.checkExitClearance(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}
