package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository interface for managing {@link AuditLog} entities.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    /** Returns all records of a specific entity, in chronological order. */
    List<AuditLog> findByEntityTypeAndEntityIdOrderByTimestampAsc(String entityType, String entityId);

    /** Returns all records of an action type, e.g.: TOOL_DELETED. */
    List<AuditLog> findByActionTypeOrderByTimestampDesc(String actionType);
}
