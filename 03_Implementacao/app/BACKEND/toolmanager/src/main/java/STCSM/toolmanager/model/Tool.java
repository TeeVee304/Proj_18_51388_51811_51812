package STCSM.toolmanager.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.SQLRestriction;
import java.time.LocalDateTime;


/**
 * DB entity representing a trackable physical tool.
 */
@Data
@Entity
@Table(name = "tool")
@SQLRestriction("deleted_at IS NULL")
public class Tool {

    /**
     * Unique identifier for the tool.
     */
    @Id
    private String id;

    /**
     * Textual description or name of the tool.
     */
    @Column(nullable = false)
    private String description;

    /**
     * Current physical status of the tool.
     *
     * Serialized as "currentStatus" in JSON (both directions) to match the
     * field name already used by every frontend consumer and by the
     * CabinetController's manually-built tool DTO for /cabinets/{id}/tools.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @JsonProperty("currentStatus")
    private ToolStatus status;

    /**
     * Timestamp of the last status update.
     */
    @Column(nullable = false)
    private LocalDateTime lastUpdated;

    
    /**
     * Timestamp indicating when the tool was soft-deleted.
     */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    /**
     * Defines current physical tracking states for a tool.
     */
    public enum ToolStatus { IN_CABINET, IN_USE, MISSING }
}
