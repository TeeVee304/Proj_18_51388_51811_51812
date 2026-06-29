package STCSM.toolmanager.cqrs.projection;

import STCSM.toolmanager.repository.OutboxEventRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * {@link EventLog} view over the audit outbox ({@code outbox_event}).
 */
@Component
public class OutboxEventLog implements EventLog {

    private final OutboxEventRepository outboxRepository;

    public OutboxEventLog(OutboxEventRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Override
    public Optional<LoggedEvent> findFirstAfter(long afterId) {
        return outboxRepository.findFirstByIdGreaterThanOrderByIdAsc(afterId)
                .map(e -> new LoggedEvent(e.getId(), e.getEventType(), e.getPayload()));
    }

    @Override
    public long maxId() {
        return outboxRepository.findMaxId().orElse(0L);
    }
}
