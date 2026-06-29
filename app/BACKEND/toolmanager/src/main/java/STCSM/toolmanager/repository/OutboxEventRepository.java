package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository interface for managing OutboxEvent entities.
 */
@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    /**
     * Retrieves the first outbox event with an ID greater than the specified ID.
     *
     * @param id Threshold event ID
     * @return Optional containing the next outbox event
     */
    Optional<OutboxEvent> findFirstByIdGreaterThanOrderByIdAsc(Long id);

    /**
     * Retrieves the maximum outbox event ID currently in the store.
     *
     * @return Optional containing the highest ID
     */
    @Query("SELECT MAX(o.id) FROM OutboxEvent o")
    Optional<Long> findMaxId();
}
