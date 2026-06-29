package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.DomainEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing {@link DomainEvent} entities.
 */
@Repository
public interface EventStoreRepository extends JpaRepository<DomainEvent, Long> {
    
    /**
     * Finds events by aggregate ID, ordered by timestamp ascending.
     *
     * @param aggregateId The ID of the aggregate.
     * @return A list of domain events for the aggregate.
     */
    List<DomainEvent> findByAggregateIdOrderByTimestampAsc(String aggregateId);

    /**
     * Finds events by aggregate ID, ordered by aggregate version ascending.
     * <p>
     * This is the correct ordering for replaying an aggregate's history: several
     * events produced in the same cabinet-close share an identical timestamp, so
     * ordering by version is the only deterministic stream order.
     *
     * @param aggregateId The ID of the aggregate.
     * @return The aggregate's event stream in causal (version) order.
     */
    List<DomainEvent> findByAggregateIdOrderByAggregateVersionAsc(String aggregateId);

    /**
     * Returns the entire event store ordered by global insertion id.
     * <p>
     * Used by the projection rebuild process to replay every event in the exact
     * order it was appended.
     *
     * @return All domain events ordered by ascending global id.
     */
    List<DomainEvent> findAllByOrderByIdAsc();

    /**
     * Returns the next event strictly after the given global id, in id order.
     * Used by the checkpointed inventory subscriber to stream the log one event
     * at a time.
     *
     * @param id The last applied global id.
     * @return The next event, or empty if caught up.
     */
    Optional<DomainEvent> findFirstByIdGreaterThanOrderByIdAsc(Long id);

    /**
     * @return The highest global event id in the store, if any.
     */
    @Query("SELECT MAX(e.id) FROM DomainEvent e")
    Optional<Long> findMaxId();

    /**
     * Finds the maximum version number for a given aggregate ID.
     *
     * @param aggregateId The ID of the aggregate.
     * @return The maximum version number, if available.
     */
    @Query("SELECT MAX(e.aggregateVersion) FROM DomainEvent e WHERE e.aggregateId = :aggregateId")
    Optional<Long> findMaxVersionByAggregateId(@Param("aggregateId") String aggregateId);
}
