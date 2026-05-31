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
     * Finds the maximum version number for a given aggregate ID.
     *
     * @param aggregateId The ID of the aggregate.
     * @return The maximum version number, if available.
     */
    @Query("SELECT MAX(e.aggregateVersion) FROM DomainEvent e WHERE e.aggregateId = :aggregateId")
    Optional<Long> findMaxVersionByAggregateId(@Param("aggregateId") String aggregateId);
}
