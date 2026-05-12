package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Collaborator;
import STCSM.toolmanager.service.CollaboratorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST responsável pela gestão de Colaboradores (Técnicos e Supervisores).
 * <p>
 * Disponibiliza endpoints CRUD básicos para o registo e listagem de recursos humanos
 * elegíveis para interagir com os armários inteligentes.
 */
@RestController
@RequestMapping("/collaborators")
public class CollaboratorController {

    private final CollaboratorService service;

    public CollaboratorController(CollaboratorService service) {
        this.service = service;
    }

    /**
     * Obtém a listagem integral de colaboradores ativos e inativos no sistema.
     *
     * @return Lista contendo todos os registos {@link Collaborator}.
     */
    @GetMapping
    public List<Collaborator> getAll() { 
        return service.getAll(); 
    }

    @GetMapping("/{id}")
    public ResponseEntity<Collaborator> getById(@PathVariable String id) {
        try {
            return ResponseEntity.ok(service.getById(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public Collaborator create(@RequestBody Collaborator collaborator) {
        return service.create(collaborator);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Collaborator> update(@PathVariable String id, @RequestBody Collaborator updated) {
        try {
            return ResponseEntity.ok(service.update(id, updated));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        try {
            service.delete(id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * GET /collaborators/{id}/exit-clearance
     * Verifica se o técnico tem ferramentas por devolver.
     * canExit:false bloqueia a saída do hangar.
     */
    @GetMapping("/{id}/exit-clearance")
    public ResponseEntity<?> exitClearance(@PathVariable String id) {
        try {
            return ResponseEntity.ok(service.checkExitClearance(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}
