package STCSM.toolmanager.cqrs.projection;

import STCSM.toolmanager.repository.EventStoreRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * {@link EventLog} view over the operational Event Store ({@code domain_event}).
 * This is the durable, ordered source the inventory read model subscribes to.
 */
@Component
public class DomainEventLog implements EventLog {

    private final EventStoreRepository eventStore;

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
