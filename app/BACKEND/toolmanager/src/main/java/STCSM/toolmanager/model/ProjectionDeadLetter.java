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
 * DB entity logging events that failed to process during projection updates.
 */
@Entity
@Table(name = "projection_dead_letter")
@Getter
@NoArgsConstructor
public class ProjectionDeadLetter {

    /**
     * Unique identifier for the dead letter entry.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Target projection name where the failure occurred.
     */
    @Column(nullable = false)
    private String projectionName;

    
    /**
     * ID of the event that caused the failure.
     */
    @Column(nullable = false)
    private long eventId;

    /**
     * Type identifier of the failed event.
     */
    @Column(nullable = false)
    private String eventType;

    /**
     * Error message or stack trace of the failure.
     */
    @Column(columnDefinition = "TEXT")
    private String error;

    /**
     * Timestamp of when the event was dead-lettered.
     */
    @Column(nullable = false)
    private LocalDateTime deadLetteredAt;

    /**
     * Records a failed projection event.
     *
     * @param projectionName Target projection identifier
     * @param eventId Problematic event identifier
     * @param eventType Type of the failed event
     * @param error Error message or stack trace
     */
    public ProjectionDeadLetter(String projectionName, long eventId, String eventType, String error) {
        this.projectionName = projectionName;
        this.eventId = eventId;
        this.eventType = eventType;
        this.error = error;
        this.deadLetteredAt = LocalDateTime.now();
    }
}
