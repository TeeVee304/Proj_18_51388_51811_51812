package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.ProjectionCheckpoint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for {@link ProjectionCheckpoint} cursors.
 */
@Repository
public interface ProjectionCheckpointRepository extends JpaRepository<ProjectionCheckpoint, String> {

    /**
     * Acquires the checkpoint row for exclusive processing.
     * <p>
     * Uses {@code FOR UPDATE SKIP LOCKED} so that, if another poller (or another
     * application instance) is already processing this projection, the query
     * returns no row instead of blocking — the caller simply backs off until the
     * next tick. This guarantees a single active processor per projection.
     *
     * @param name The projection name.
     * @return The locked checkpoint, or empty if currently held elsewhere.
     */
    @Query(value = "SELECT * FROM projection_checkpoint c WHERE c.projection_name = :name FOR UPDATE SKIP LOCKED",
            nativeQuery = true)
    Optional<ProjectionCheckpoint> lockForProcessing(@Param("name") String name);
}
