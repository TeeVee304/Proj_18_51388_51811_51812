package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "domain_event")
@Data
public class DomainEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String aggregateId; // e.g. Cabinet ID

    @Column(nullable = false)
    private String eventType; // e.g. ToolWithdrawnEvent

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload; // JSON representation of the event

    @Column(nullable = false)
    private LocalDateTime timestamp;

    public DomainEvent() {}

    public DomainEvent(String aggregateId, String eventType, String payload, LocalDateTime timestamp) {
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.payload = payload;
        this.timestamp = timestamp;
    }
}
