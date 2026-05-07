package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.DomainEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventStoreRepository extends JpaRepository<DomainEvent, Long> {
    List<DomainEvent> findByAggregateIdOrderByTimestampAsc(String aggregateId);
}
