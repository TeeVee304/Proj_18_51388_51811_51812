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
 * Transactional outbox row for events that have no natural durable log of their
 * own (currently administrative/audit actions).
 * <p>
 * CRUD services insert a row here in the same transaction as the state change,
 * so the fact is durable and ordered. A checkpointed subscriber
 * ({@code AuditProjectionDispatcher}) relays it to the audit read model. This
 * removes the previous fire-and-forget in-memory publish for audit events.
 */
@Entity
@Table(name = "outbox_event")
@Getter
@NoArgsConstructor
public class OutboxEvent {

    /** Global, monotonically increasing id — the subscriber's ordering key. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(nullable = false)
    private LocalDateTime occurredAt;

    public OutboxEvent(String eventType, String payload, LocalDateTime occurredAt) {
        this.eventType = eventType;
        this.payload = payload;
        this.occurredAt = occurredAt;
    }
}
