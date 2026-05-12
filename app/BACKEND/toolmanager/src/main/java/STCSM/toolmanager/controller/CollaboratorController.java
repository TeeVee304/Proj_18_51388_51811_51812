package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.Collaborator;
import STCSM.toolmanager.service.CollaboratorService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Controlador REST responsável pela gestão de Colaboradores (Técnicos e Admins).
 * <p>
 * Disponibiliza endpoints CRUD básicos para o registo e listagem de recursos humanos
 * elegíveis para interagir com os armários inteligentes.
 */
@RestController
@RequestMapping("/collaborators")
public class CollaboratorController {

    private final CollaboratorService collaboratorService;

    public CollaboratorController(CollaboratorService collaboratorService) {
        this.collaboratorService = collaboratorService;
    }

    /**
     * Obtém a listagem integral de colaboradores ativos e inativos no sistema.
     *
     * @return Lista contendo todos os registos {@link Collaborator}.
     */
    @GetMapping
    public List<Collaborator> getAll() { 
        return collaboratorService.getAll(); 
    }

    @GetMapping("/{id}")
    public ResponseEntity<Collaborator> getById(@PathVariable String id) {
        try {
            return ResponseEntity.ok(collaboratorService.getById(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public Collaborator create(@RequestBody Collaborator collaborator) {
        return collaboratorService.create(collaborator);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Collaborator> update(@PathVariable String id, @RequestBody Collaborator updated) {
        try {
            return ResponseEntity.ok(collaboratorService.update(id, updated));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        try {
            collaboratorService.delete(id);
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
            return ResponseEntity.ok(collaboratorService.checkExitClearance(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}
