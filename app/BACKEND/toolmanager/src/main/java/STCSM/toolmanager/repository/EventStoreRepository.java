package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.DomainEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for managing domain events in the event store.
 */
@Repository
public interface EventStoreRepository extends JpaRepository<DomainEvent, Long> {
    
    /**
     * Retrieves all events for a specific aggregate, ordered by timestamp.
     *
     * @param aggregateId Aggregate identifier
     * @return List of domain events
     */
    List<DomainEvent> findByAggregateIdOrderByTimestampAsc(String aggregateId);

    /**
     * Retrieves all events for a specific aggregate, ordered by version.
     *
     * @param aggregateId Aggregate identifier
     * @return List of domain events
     */
    List<DomainEvent> findByAggregateIdOrderByAggregateVersionAsc(String aggregateId);

    /**
     * Retrieves all events ordered by their primary key.
     *
     * @return List of all domain events
     */
    List<DomainEvent> findAllByOrderByIdAsc();

    /**
     * Retrieves all events with an ID up to (and including) the given ID, ordered by ID.
     *
     * @param id the upper bound (inclusive) event ID
     * @return List of domain events up to that ID
     */
    List<DomainEvent> findByIdLessThanEqualOrderByIdAsc(Long id);

    /**
     * Retrieves the first event with an ID greater than the specified ID.
     *
     * @param id The threshold ID
     * @return Optional containing the next domain event
     */
    Optional<DomainEvent> findFirstByIdGreaterThanOrderByIdAsc(Long id);

    /**
     * Retrieves the maximum event ID currently in the store.
     *
     * @return Optional containing the highest ID
     */
    @Query("SELECT MAX(e.id) FROM DomainEvent e")
    Optional<Long> findMaxId();

    /**
     * Retrieves the highest aggregate version for a specific aggregate.
     *
     * @param aggregateId Aggregate identifier
     * @return Optional containing the highest version number
     */
    @Query("SELECT MAX(e.aggregateVersion) FROM DomainEvent e WHERE e.aggregateId = :aggregateId")
    Optional<Long> findMaxVersionByAggregateId(@Param("aggregateId") String aggregateId);
}
