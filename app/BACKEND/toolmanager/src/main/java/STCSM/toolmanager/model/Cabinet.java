package STCSM.toolmanager.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.persistence.Convert;
import STCSM.toolmanager.security.PiiAttributeConverter;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDateTime;


/**
 * DB entity representing a physical tool storage cabinet.
 */
@Entity
@Table(name = "cabinet")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
public class Cabinet {


    /**
     * Unique identifier for the cabinet.
     */
    @Id
    private String id;


    /**
     * Physical location of the cabinet.
     */
    @Column(nullable = false)
    private String location;


    /**
     * MAC address for network identification.
     */
    @Column(nullable = false)
    private String macAddress;


    /**
     * Maximum number of tools the cabinet can hold.
     */
    @Column(nullable = false)
    private Integer capacity;


    /**
     * Current network connectivity status.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NetworkStatus networkStatus;


    /**
     * Current IP address of the cabinet on the network.
     */
    @Column
    private String ipAddress;

    @JsonIgnore
    @Convert(converter = PiiAttributeConverter.class)
    @Column(name = "hmac_secret")
    private String hmacSecret;


    /**
     * Indicates whether the cabinet is currently locked.
     */
    @Column(name = "is_locked", nullable = false)
    private boolean isLocked = false;


    /**
     * Indicates whether the cabinet is currently suspended (bypass mode).
     * A suspended cabinet is intentionally taken out of normal monitoring
     * (see UC05): heartbeat-based offline detection and offline alerts are
     * silenced for it until a supervisor/admin resumes it.
     */
    @Column(name = "suspended", nullable = false, columnDefinition = "boolean not null default false")
    private boolean suspended = false;


    /**
     * Timestamp of when the cabinet was placed into bypass/suspension.
     */
    @Column(name = "suspended_at")
    private LocalDateTime suspendedAt;


    /**
     * Timestamp of the last received heartbeat signal.
     */
    @Column
    private LocalDateTime lastHeartbeat;


    /**
     * Timestamp indicating when the cabinet was soft-deleted.
     */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;


    /**
     * Defines possible network connectivity states for a cabinet.
     */
    public enum NetworkStatus {
        ONLINE,
        OFFLINE
    }


    /**
     * Transitions the network status to offline.
     */
    public void markOffline() {
        this.networkStatus = NetworkStatus.OFFLINE;
    }


    /**
     * Updates the last heartbeat timestamp and sets status to online.
     *
     * @param timestamp Heartbeat reception time
     */
    public void recordHeartbeat(LocalDateTime timestamp) {
        this.lastHeartbeat = timestamp;
        this.networkStatus = NetworkStatus.ONLINE;
    }
}
