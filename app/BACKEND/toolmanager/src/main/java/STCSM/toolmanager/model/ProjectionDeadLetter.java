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
 * Records a poison event that a projection failed to apply after the maximum
 * number of retries. The subscriber dead-letters the event and advances past it
 * so a single bad event cannot block the projection forever. These rows are for
 * forensic inspection and manual reprocessing.
 */
@Entity
@Table(name = "projection_dead_letter")
@Getter
@NoArgsConstructor
public class ProjectionDeadLetter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String projectionName;

    /** Global id of the offending event in its source log. */
    @Column(nullable = false)
    private long eventId;

    @Column(nullable = false)
    private String eventType;

    @Column(columnDefinition = "TEXT")
    private String error;

    @Column(nullable = false)
    private LocalDateTime deadLetteredAt;

    public ProjectionDeadLetter(String projectionName, long eventId, String eventType, String error) {
        this.projectionName = projectionName;
        this.eventId = eventId;
        this.eventType = eventType;
        this.error = error;
        this.deadLetteredAt = LocalDateTime.now();
    }
}
