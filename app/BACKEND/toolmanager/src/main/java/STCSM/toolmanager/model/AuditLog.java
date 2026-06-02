package STCSM.toolmanager.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Represents an immutable audit log record.
 */
@Entity
@Table(name = "audit_log")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Action type, e.g.: TOOL_CREATED, CABINET_DELETED. */
    @Column(nullable = false)
    private String actionType;

    /** Name of the affected entity, e.g.: Tool, Cabinet, Employee. */
    @Column(nullable = false)
    private String entityType;

    /** Identifier of the affected entity. */
    @Column(nullable = false)
    private String entityId;

    /**
     * JSON snapshot with the entity's main fields at the time of the action.
     * Allows state reconstruction without querying master data tables.
     */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    /**
     * Identifier of the operator who triggered the action.
     * Uses "system" while no authentication is configured.
     */
    @Column(nullable = false)
    private String performedBy;

    @Column(nullable = false)
    private LocalDateTime timestamp;

    protected AuditLog() {}

    public AuditLog(String actionType, String entityType, String entityId,
                    String payload, String performedBy, LocalDateTime timestamp) {
        this.actionType  = actionType;
        this.entityType  = entityType;
        this.entityId    = entityId;
        this.payload     = payload;
        this.performedBy = performedBy;
        this.timestamp   = timestamp;
    }

    // --- Getters (read-only – immutable after creation) ---

    public Long getId()            { return id; }
    public String getActionType()  { return actionType; }
    public String getEntityType()  { return entityType; }
    public String getEntityId()    { return entityId; }
    public String getPayload()     { return payload; }
    public String getPerformedBy() { return performedBy; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
