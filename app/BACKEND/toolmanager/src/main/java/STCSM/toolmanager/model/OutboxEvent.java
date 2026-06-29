package STCSM.toolmanager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


/**
 * DB entity representing a pending integration event in the transactional outbox pattern.
 */
@Entity
@Table(name = "outbox_event")
@Getter
@NoArgsConstructor
public class OutboxEvent {

    
    /**
     * Unique identifier for the outbox event.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Type identifier for the event.
     */
    @Column(nullable = false)
    private String eventType;

    /**
     * JSON payload containing the event's data.
     */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    /**
     * Timestamp of when the event occurred.
     */
    @Column(nullable = false)
    private LocalDateTime occurredAt;

    /**
     * Constructs a new outbox event.
     *
     * @param eventType Type of the outgoing event
     * @param payload Serialized event data
     * @param occurredAt Timestamp of event creation
     */
    public OutboxEvent(String eventType, String payload, LocalDateTime occurredAt) {
        this.eventType = eventType;
        this.payload = payload;
        this.occurredAt = occurredAt;
    }
}
