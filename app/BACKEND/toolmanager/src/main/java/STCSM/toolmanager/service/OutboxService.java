package STCSM.toolmanager.service;

import STCSM.toolmanager.cqrs.event.AdminActionEvent;
import STCSM.toolmanager.model.OutboxEvent;
import STCSM.toolmanager.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Service encapsulating business rules for outbox event management.
 * Handles persisting administrative events for reliable asynchronous processing.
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
     * Appends an administrative action event to the outbox for background processing.
     *
     * @param event the admin action event to serialize and save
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
