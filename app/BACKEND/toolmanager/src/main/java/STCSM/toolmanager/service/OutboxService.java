package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.model.OutboxEvent;
import STCSM.toolmanager.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Writes events to the transactional outbox.
 * <p>
 * Intentionally <b>not</b> annotated with its own transaction: it must join the
 * caller's transaction so the outbox row commits atomically with the state
 * change that produced it (the essence of the transactional-outbox pattern).
 */
@Service
public class OutboxService {

    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public OutboxService(OutboxEventRepository outboxRepository, ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    /**
     * Appends an administrative action to the outbox within the caller's
     * transaction.
     *
     * @param event The admin action to record.
     */
    public void append(AdminActionEvent event) {
        outboxRepository.save(new OutboxEvent("AdminActionEvent", serialize(event), LocalDateTime.now()));
    }

    private String serialize(AdminActionEvent event) {
        try {
            return objectMapper.writeValueAsString(event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize AdminActionEvent for outbox", e);
        }
    }
}
