package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;


/**
 *Snapshot da DB: Entidade JPA (tabela integrity_snapshot) que grava o estado da última cadeia de integridade válida.
 */

@Entity
@Table(name = "integrity_snapshot")
@Getter
public class IntegritySnapshot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private long eventCount;

    @Column(nullable = false)
    private long lastEventId;

    @Column(nullable = false, length = 64)
    private String sha256Hash;

    @Column(nullable = false)
    private LocalDateTime computedAt;

    @Column(length = 1024)
    private String signature;

    public IntegritySnapshot() {
    }

    public IntegritySnapshot(long eventCount, long lastEventId, String sha256Hash, LocalDateTime computedAt, String signature) {
        this.eventCount = eventCount;
        this.lastEventId = lastEventId;
        this.sha256Hash = sha256Hash;
        this.computedAt = computedAt;
        this.signature = signature;
    }

    public String signedPayload() {
        return eventCount + "|" + lastEventId + "|" + sha256Hash + "|" + computedAt;
    }
}