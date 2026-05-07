package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.DomainEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EventStoreRepository extends JpaRepository<DomainEvent, Long> {
    
    List<DomainEvent> findByAggregateIdOrderByTimestampAsc(String aggregateId);

    @Query("SELECT MAX(e.aggregateVersion) FROM DomainEvent e WHERE e.aggregateId = :aggregateId")
    Optional<Long> findMaxVersionByAggregateId(@Param("aggregateId") String aggregateId);
}
