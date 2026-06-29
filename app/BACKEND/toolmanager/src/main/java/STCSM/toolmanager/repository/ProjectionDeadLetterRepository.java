package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.ProjectionDeadLetter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository interface for managing ProjectionDeadLetter entities.
 */
@Repository
public interface ProjectionDeadLetterRepository extends JpaRepository<ProjectionDeadLetter, Long> {
}
