package STCSM.toolmanager.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Registo imutável de uma ação administrativa sobre dados-mestre.
 * Persiste no audit_log, separado do Event Store operacional.
 */
@Entity
@Table(name = "audit_log")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Tipo de ação, ex.: TOOL_CREATED, CABINET_DELETED. */
    @Column(nullable = false)
    private String actionType;

    /** Nome da entidade afetada, ex.: Tool, Cabinet, Collaborator. */
    @Column(nullable = false)
    private String entityType;

    /** Identificador da entidade afetada. */
    @Column(nullable = false)
    private String entityId;

    /**
     * Snapshot JSON com os campos principais da entidade no momento da ação.
     * Permite reconstrução do estado sem consultar tabelas de dados-mestre.
     */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    /**
     * Identificador do operador que desencadeou a ação.
     * Usa "system" enquanto não houver autenticação configurada.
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

    // --- Getters (read-only – imutável após criação) ---

    public Long getId()            { return id; }
    public String getActionType()  { return actionType; }
    public String getEntityType()  { return entityType; }
    public String getEntityId()    { return entityId; }
    public String getPayload()     { return payload; }
    public String getPerformedBy() { return performedBy; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
