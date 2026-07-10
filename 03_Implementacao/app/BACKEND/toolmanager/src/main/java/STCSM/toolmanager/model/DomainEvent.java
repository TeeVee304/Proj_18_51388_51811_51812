package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Getter;
import java.time.LocalDateTime;


/**
 * DB entity persisting domain events for event sourcing and aggregate history.
 */
@Entity
@Table(name = "domain_event", uniqueConstraints = {
    @UniqueConstraint(name = "uk_domain_event_aggregate_version", columnNames = {"aggregateId", "aggregateVersion"})
})
@Getter
public class DomainEvent {

    /**
     * Unique identifier for the domain event.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Identifier of the aggregate to which this event belongs.
     */
    @Column(nullable = false)
    private String aggregateId; 

    /**
     * Sequential version number of the aggregate after this event.
     */
    @Column(nullable = false)
    private Long aggregateVersion; 

    /**
     * Type identifier for the domain event.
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
    private LocalDateTime timestamp;

    
    /**
     * Default constructor required by JPA.
     */
    public DomainEvent() {}

    
    /**
     * Initializes a domain event.
     *
     * @param aggregateId Target aggregate identifier
     * @param aggregateVersion Version of the aggregate after the event
     * @param eventType Domain event type string
     * @param payload Serialized event state
     * @param timestamp Event occurrence time
     */
    public DomainEvent(String aggregateId, Long aggregateVersion, String eventType, String payload, LocalDateTime timestamp) {
        this.aggregateId = aggregateId;
        this.aggregateVersion = aggregateVersion;
        this.eventType = eventType;
        this.payload = payload;
        this.timestamp = timestamp;
    }
}
