package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "auth_method")
@Inheritance(strategy = InheritanceType.JOINED)
public class AuthMethod {

    @Id
    private String credentialId;

    @ManyToOne
    @JoinColumn(name = "collaborator_id", nullable = false)
    private Collaborator collaborator;

    @Column(nullable = false)
    private LocalDateTime issuedAt;

    @Column(nullable = false)
    private LocalDateTime expiresAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CredentialStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuthType type;

    public enum CredentialStatus { ACTIVE, REVOKED }
    public enum AuthType { RFID, IRIS, FINGERPRINT }
}
