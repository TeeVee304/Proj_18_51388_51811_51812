package STCSM.toolmanager.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;


/**
 * DB entity recording system-wide audit events and state changes.
 */
@Entity
@Table(name = "audit_log")
public class AuditLog {

    /**
     * Primary key for the audit log entry.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    
    /**
     * Type of action performed (e.g., CREATE, UPDATE, DELETE).
     */
    @Column(nullable = false)
    private String actionType;

    
    /**
     * Domain type of the targeted entity.
     */
    @Column(nullable = false)
    private String entityType;

    
    /**
     * Identifier of the targeted entity.
     */
    @Column(nullable = false)
    private String entityId;

    
    /**
     * Serialized state or context data of the event.
     */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    
    /**
     * Identifier of the user or system that initiated the action.
     */
    @Column(nullable = false)
    private String performedBy;

    /**
     * Timestamp of when the event occurred.
     */
    @Column(nullable = false)
    private LocalDateTime timestamp;

    /**
     * Default constructor for JPA.
     */
    protected AuditLog() {}

    /**
     * Constructs a new audit log entry.
     *
     * @param actionType Operation performed
     * @param entityType Target entity domain type
     * @param entityId Target entity identifier
     * @param payload Serialized state or context data
     * @param performedBy User or system identifier initiating the action
     * @param timestamp Event occurrence time
     */
    public AuditLog(String actionType, String entityType, String entityId,
                    String payload, String performedBy, LocalDateTime timestamp) {
        this.actionType  = actionType;
        this.entityType  = entityType;
        this.entityId    = entityId;
        this.payload     = payload;
        this.performedBy = performedBy;
        this.timestamp   = timestamp;
    }

    

    /**
     * Retrieves the primary key.
     * @return Audit log ID
     */
    public Long getId()            { return id; }

    /**
     * Retrieves the operation type.
     * @return Action type
     */
    public String getActionType()  { return actionType; }

    /**
     * Retrieves the target entity type.
     * @return Entity type
     */
    public String getEntityType()  { return entityType; }

    /**
     * Retrieves the target entity identifier.
     * @return Entity ID
     */
    public String getEntityId()    { return entityId; }

    /**
     * Retrieves the serialized payload.
     * @return Payload string
     */
    public String getPayload()     { return payload; }

    /**
     * Retrieves the initiator of the action.
     * @return User or system identifier
     */
    public String getPerformedBy() { return performedBy; }

    /**
     * Retrieves the event timestamp.
     * @return Event time
     */
    public LocalDateTime getTimestamp() { return timestamp; }
}
