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

    /** Retorna todos os registos de uma entidade específica, em ordem cronológica. */
    List<AuditLog> findByEntityTypeAndEntityIdOrderByTimestampAsc(String entityType, String entityId);

    /** Retorna todos os registos de um tipo de ação, ex.: TOOL_DELETED. */
    List<AuditLog> findByActionTypeOrderByTimestampDesc(String actionType);
}
