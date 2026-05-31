package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.AuditLog;
import STCSM.toolmanager.service.AuditLogService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoint de leitura para consulta do registo de ações administrativas.
 * Todos os métodos são GET — este controlador é estritamente read-only.
 */
@RestController
@RequestMapping("/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    /**
     * GET /audit-logs
     * Devolve todos os registos de auditoria, do mais recente para o mais antigo.
     */
    @GetMapping
    public List<AuditLog> getAll() {
        return auditLogService.getAll();
    }

    /**
     * GET /audit-logs/{entityType}/{entityId}
     * Devolve o histórico completo de ações sobre uma entidade específica.
     * Exemplo: GET /audit-logs/Tool/TOOL-001
     */
    @GetMapping("/{entityType}/{entityId}")
    public ResponseEntity<List<AuditLog>> getByEntity(
            @PathVariable String entityType,
            @PathVariable String entityId) {

        List<AuditLog> entries = auditLogService.getByEntity(entityType, entityId);

        return entries.isEmpty()
                ? ResponseEntity.notFound().build()
                : ResponseEntity.ok(entries);
    }
}
