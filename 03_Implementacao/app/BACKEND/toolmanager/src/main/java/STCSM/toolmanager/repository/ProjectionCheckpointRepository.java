package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.ProjectionCheckpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository interface for managing ProjectionCheckpoint entities.
 */
@Repository
public interface ProjectionCheckpointRepository extends JpaRepository<ProjectionCheckpoint, String> {

    /**
     * Retrieves and locks a projection checkpoint for exclusive processing.
     *
     * @param name Name of the projection
     * @return Optional containing the locked checkpoint if found
     */
    @Query(value = "SELECT * FROM projection_checkpoint c WHERE c.projection_name = :name FOR UPDATE SKIP LOCKED",
            nativeQuery = true)
    Optional<ProjectionCheckpoint> lockForProcessing(@Param("name") String name);
}
