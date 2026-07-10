package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.SecurityAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing SecurityAuditLog entities.
 */
@Repository
public interface SecurityAuditLogRepository extends JpaRepository<SecurityAuditLog, Long> {

    Optional<SecurityAuditLog> findTopByOrderByIdDesc();

    List<SecurityAuditLog> findAllByOrderByIdAsc();
}
