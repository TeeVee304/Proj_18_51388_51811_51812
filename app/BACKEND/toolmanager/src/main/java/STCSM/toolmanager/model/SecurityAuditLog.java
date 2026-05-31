package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

/**
 * Represents a security audit log entry.
 */
@Entity
@Table(name = "security_audit_log")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SecurityAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime timestamp;
    
    private String actor; // username or cabinetId
    
    private String action; // e.g., LOGIN, HMAC_AUTH, REMOTE_LOCK
    
    private String resource; // e.g., CABINET_A1
    
    private String status; // e.g., SUCCESS, FAILURE
    
    @Column(length = 1000)
    private String details;
    
    private String ipAddress;
}
