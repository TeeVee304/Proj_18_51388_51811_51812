package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Getter;
import java.time.LocalDateTime;

/**
 * Represents a domain event.
 */
@Entity
@Table(name = "domain_event", uniqueConstraints = {
    @UniqueConstraint(name = "uk_domain_event_aggregate_version", columnNames = {"aggregateId", "aggregateVersion"})
})
@Getter
public class DomainEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String aggregateId; // e.g. Cabinet ID ou Tool ID

    @Column(nullable = false)
    private Long aggregateVersion; // Incremental version per aggregate

    @Column(nullable = false)
    private String eventType; // e.g. ToolWithdrawnEvent

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload; // JSON representation of the event

    @Column(nullable = false)
    private LocalDateTime timestamp;

    /**
     * Default constructor.
     */
    public DomainEvent() {}

    /**
     * Creates a new DomainEvent.
     *
     * @param aggregateId The ID of the aggregate.
     * @param aggregateVersion The version of the aggregate.
     * @param eventType The type of the event.
     * @param payload The event data.
     * @param timestamp The time the event occurred.
     */
    public DomainEvent(String aggregateId, Long aggregateVersion, String eventType, String payload, LocalDateTime timestamp) {
        this.aggregateId = aggregateId;
        this.aggregateVersion = aggregateVersion;
        this.eventType = eventType;
        this.payload = payload;
        this.timestamp = timestamp;
    }
}
