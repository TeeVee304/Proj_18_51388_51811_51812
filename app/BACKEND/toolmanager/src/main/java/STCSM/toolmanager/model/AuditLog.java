package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "audit_log")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime timestamp;
    
    private String actor; // username ou cabinetId
    
    private String action; // EX: LOGIN, TOOL_WITHDRAWAL, CABINET_OPEN
    
    private String resource; // EX: CABINET_A1, TOOL_001
    
    private String status; // EX: SUCCESS, FAILURE
    
    @Column(length = 1000)
    private String details;
    
    private String ipAddress;
}
