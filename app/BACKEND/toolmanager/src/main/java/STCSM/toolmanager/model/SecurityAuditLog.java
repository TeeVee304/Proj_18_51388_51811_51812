package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;


/**
 * DB entity storing security-related audit events.
 */
@Entity
@Table(name = "security_audit_log")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SecurityAuditLog {

    /**
     * Unique identifier for the security audit log.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Timestamp of the security event.
     */
    private LocalDateTime timestamp;
    
    /**
     * User or system component that initiated the action.
     */
    @Convert(converter = STCSM.toolmanager.security.PiiAttributeConverter.class)
    private String actor; 
    
    /**
     * Security-related action performed.
     */
    private String action; 
    
    /**
     * Target resource of the action.
     */
    private String resource; 
    
    /**
     * Result status (e.g., SUCCESS, FAILURE).
     */
    private String status; 
    
    /**
     * Additional details or context of the event.
     */
    @Convert(converter = STCSM.toolmanager.security.PiiAttributeConverter.class)
    @Column(length = 1000)
    private String details;
    
    /**
     * IP address from which the action was initiated.
     */
    private String ipAddress;

    @Column(length = 64)
    private String previousHash;

    @Column(length = 64)
    private String entryHash;
}
