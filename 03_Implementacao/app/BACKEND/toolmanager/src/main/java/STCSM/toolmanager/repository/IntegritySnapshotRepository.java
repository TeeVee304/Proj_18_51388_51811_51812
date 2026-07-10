package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.IntegritySnapshot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;


/**
 *Interface JPA Repository para gerir a gravação de snapshots
 */
public interface IntegritySnapshotRepository extends JpaRepository<IntegritySnapshot, Long> {
    Optional<IntegritySnapshot> findTopByOrderByIdDesc();
}