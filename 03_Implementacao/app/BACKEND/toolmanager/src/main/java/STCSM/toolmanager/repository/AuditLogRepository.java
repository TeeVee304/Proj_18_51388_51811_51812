package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for persisting and querying audit logs.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    /**
     * Finds audit logs for a specific entity, ordered by timestamp ascending.
     *
     * @param entityType Type of the entity
     * @param entityId Identifier of the entity
     * @return List of matching audit logs
     */
    List<AuditLog> findByEntityTypeAndEntityIdOrderByTimestampAsc(String entityType, String entityId);

    /**
     * Finds audit logs by action type, ordered by timestamp descending.
     *
     * @param actionType Action type to filter by
     * @return List of matching audit logs
     */
    List<AuditLog> findByActionTypeOrderByTimestampDesc(String actionType);
}
