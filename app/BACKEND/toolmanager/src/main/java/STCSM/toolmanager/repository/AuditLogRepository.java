package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByActor(String actor);
    List<AuditLog> findByAction(String action);
}
