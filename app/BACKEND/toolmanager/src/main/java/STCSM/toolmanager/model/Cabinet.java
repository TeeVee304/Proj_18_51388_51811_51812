package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.SQLRestriction;
import java.time.LocalDateTime;

/**
 * Represents a smart cabinet.
 */
@Entity
@Table(name = "cabinet")
@SQLRestriction("deleted_at IS NULL")
@Getter
@Setter
@NoArgsConstructor
public class Cabinet {

    /**
     * Unique identifier of the cabinet.
     */
    @Id
    private String id;

    /**
     * Physical location of the cabinet (e.g.: Hangar, Zone).
     */
    @Column(nullable = false)
    private String location;

    /**
     * MAC address of the cabinet's controller device.
     */
    @Column(nullable = false)
    private String macAddress;

    /**
     * Maximum capacity of tools allocatable to the cabinet.
     */
    @Column(nullable = false)
    private Integer capacity;

    /**
     * Current connectivity state of the cabinet on the network.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NetworkStatus networkStatus;

    /**
     * IP address assigned to the physical cabinet (Raspberry Pi).
     * Used for submitting remote commands (e.g.: physical locking).
     */
    @Column
    private String ipAddress;

    /**
     * Whether the cabinet is currently locked remotely.
     */
    @Column(name = "is_locked", nullable = false)
    private boolean isLocked = false;

    /**
     * Timestamp of the last received activity signal (heartbeat).
     * Used by connectivity monitoring.
     */
    @Column
    private LocalDateTime lastHeartbeat;

    /**
     * Filled in at the time of a logical removal (soft delete).
     * NULL indicates that the cabinet is active in the system.
     */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    /**
     * Enumeration of possible connectivity states.
     */
    public enum NetworkStatus { 
        ONLINE, 
        OFFLINE 
    }

    /**
     * Marks the cabinet as offline.
     */
    public void markOffline() {
        this.networkStatus = NetworkStatus.OFFLINE;
    }

    /**
     * Records a heartbeat from the cabinet.
     *
     * @param timestamp The time the heartbeat was received.
     */
    public void recordHeartbeat(LocalDateTime timestamp) {
        this.lastHeartbeat = timestamp;
        this.networkStatus = NetworkStatus.ONLINE;
    }
}
