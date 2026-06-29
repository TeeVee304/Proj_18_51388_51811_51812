package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for the {@link OutboxEvent} log.
 */
@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {

    /**
     * Next outbox event strictly after the given id, in id order.
     *
     * @param id The last applied global id.
     * @return The next event, or empty if caught up.
     */
    Optional<OutboxEvent> findFirstByIdGreaterThanOrderByIdAsc(Long id);

    /**
     * @return The highest outbox id, if any.
     */
    @Query("SELECT MAX(o.id) FROM OutboxEvent o")
    Optional<Long> findMaxId();
}
