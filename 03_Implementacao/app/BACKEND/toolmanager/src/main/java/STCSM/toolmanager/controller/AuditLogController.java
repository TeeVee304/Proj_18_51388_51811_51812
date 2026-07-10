package STCSM.toolmanager.controller;

import STCSM.toolmanager.model.AuditLog;
import STCSM.toolmanager.service.AuditLogService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


/**
 * Controller exposing endpoints for retrieving audit log entries.
 */
@RestController
@RequestMapping("/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    /**
     * Constructs the controller.
     *
     * @param auditLogService the service providing audit log retrieval logic
     */
    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    
    /**
     * Retrieves all available audit logs.
     *
     * @return list of audit log entities
     */
    @GetMapping
    public List<AuditLog> getAll() {
        return auditLogService.getAll();
    }

    
    /**
     * Retrieves audit logs for a specific entity type and ID.
     *
     * @param entityType the type of the entity
     * @param entityId the unique identifier of the entity
     * @return ResponseEntity containing the audit logs or HTTP 404 if none exist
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
