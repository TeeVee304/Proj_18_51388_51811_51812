package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "cabinet")
public class Cabinet {

    @Id
    private String id;

    @Column(nullable = false)
    private String location;

    @Column(nullable = false)
    private String macAddress;

    @Column(nullable = false)
    private Integer capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NetworkStatus networkStatus;

    public enum NetworkStatus { ONLINE, OFFLINE }
}