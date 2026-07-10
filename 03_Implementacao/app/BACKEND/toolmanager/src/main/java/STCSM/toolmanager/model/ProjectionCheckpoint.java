package STCSM.toolmanager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;


/**
 * DB entity tracking the processing progress of event-sourced projections.
 */
@Entity
@Table(name = "projection_checkpoint")
@Getter
@Setter
@NoArgsConstructor
public class ProjectionCheckpoint {

    
    /**
     * Name of the projection being tracked.
     */
    @Id
    @Column(name = "projection_name")
    private String projectionName;

    
    /**
     * Sequence ID of the last successfully processed event.
     */
    @Column(nullable = false)
    private long lastEventId;

    
    /**
     * Number of processing failures encountered.
     */
    @Column(nullable = false)
    private int failureCount;

    /**
     * Timestamp of the last checkpoint update.
     */
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Initializes a projection checkpoint.
     *
     * @param projectionName Identifier of the projection
     * @param lastEventId ID of the last successfully processed event
     */
    public ProjectionCheckpoint(String projectionName, long lastEventId) {
        this.projectionName = projectionName;
        this.lastEventId = lastEventId;
        this.failureCount = 0;
        this.updatedAt = LocalDateTime.now();
    }
}
