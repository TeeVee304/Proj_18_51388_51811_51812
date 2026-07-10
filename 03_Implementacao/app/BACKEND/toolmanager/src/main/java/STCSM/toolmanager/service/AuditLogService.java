package STCSM.toolmanager.service;

import STCSM.toolmanager.model.AuditLog;
import STCSM.toolmanager.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * Service encapsulating business rules for audit logs.
 * Provides read-only access to system audit logs.
 */
@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    /**
     * Retrieves all audit logs sorted by timestamp in descending order.
     *
     * @return a list of all audit logs
     */
    public List<AuditLog> getAll() {
        return auditLogRepository.findAll(Sort.by(Sort.Direction.DESC, "timestamp"));
    }

    /**
     * Retrieves audit logs for a specific entity, ordered by timestamp ascending.
     *
     * @param entityType the type of the entity
     * @param entityId   the ID of the entity
     * @return a list of audit logs matching the entity
     */
    public List<AuditLog> getByEntity(String entityType, String entityId) {
        return auditLogRepository.findByEntityTypeAndEntityIdOrderByTimestampAsc(entityType, entityId);
    }
}
