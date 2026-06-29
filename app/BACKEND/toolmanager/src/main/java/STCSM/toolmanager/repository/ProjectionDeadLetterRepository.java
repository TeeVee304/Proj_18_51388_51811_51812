package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.ProjectionDeadLetter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository for {@link ProjectionDeadLetter} records.
 */
@Repository
public interface ProjectionDeadLetterRepository extends JpaRepository<ProjectionDeadLetter, Long> {
}
