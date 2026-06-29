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
 * Durable cursor of a read-model subscriber over an ordered event log.
 * <p>
 * Each projection (e.g. {@code "inventory"}, {@code "audit"}) owns one row that
 * records the global id of the last event it has successfully applied. The
 * subscriber advances this cursor in the same transaction as the projection
 * write, which is what makes the live projection crash-safe and
 * effectively-once relative to the read model.
 */
@Entity
@Table(name = "projection_checkpoint")
@Getter
@Setter
@NoArgsConstructor
public class ProjectionCheckpoint {

    /** Logical projection name (e.g. "inventory", "audit"). */
    @Id
    @Column(name = "projection_name")
    private String projectionName;

    /** Global id of the last event successfully applied (0 = none yet). */
    @Column(nullable = false)
    private long lastEventId;

    /** Consecutive failures on the current head event (for retry/dead-letter). */
    @Column(nullable = false)
    private int failureCount;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public ProjectionCheckpoint(String projectionName, long lastEventId) {
        this.projectionName = projectionName;
        this.lastEventId = lastEventId;
        this.failureCount = 0;
        this.updatedAt = LocalDateTime.now();
    }
}
