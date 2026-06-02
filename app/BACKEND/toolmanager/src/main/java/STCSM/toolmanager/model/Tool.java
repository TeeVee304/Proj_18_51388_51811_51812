package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.SQLRestriction;
import java.time.LocalDateTime;

/**
 * Represents a tool in the system.
 */
@Data
@Entity
@Table(name = "tool")
@SQLRestriction("deleted_at IS NULL")
public class Tool {

    @Id
    private String id;

    @Column(nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ToolStatus status;

    @Column(nullable = false)
    private LocalDateTime lastUpdated;

    /**
     * Filled in at the time of a logical removal (soft delete).
     * NULL indicates that the tool is active in the system.
     */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    public enum ToolStatus { IN_CABINET, IN_USE, MISSING }
}
