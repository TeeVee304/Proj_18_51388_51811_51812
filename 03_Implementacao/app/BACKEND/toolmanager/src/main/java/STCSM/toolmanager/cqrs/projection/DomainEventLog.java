package STCSM.toolmanager.cqrs.projection;

import STCSM.toolmanager.repository.EventStoreRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Implementation of EventLog backed by the main domain event store repository.
 */
@Component
public class DomainEventLog implements EventLog {

    private final EventStoreRepository eventStore;

    /**
     * Constructs a new DomainEventLog.
     *
     * @param eventStore the repository accessing the domain event store
     */
    public DomainEventLog(EventStoreRepository eventStore) {
        this.eventStore = eventStore;
    }

    @Override
    public Optional<LoggedEvent> findFirstAfter(long afterId) {
        return eventStore.findFirstByIdGreaterThanOrderByIdAsc(afterId)
                .map(e -> new LoggedEvent(e.getId(), e.getEventType(), e.getPayload()));
    }

    @Override
    public long maxId() {
        return eventStore.findMaxId().orElse(0L);
    }
}
