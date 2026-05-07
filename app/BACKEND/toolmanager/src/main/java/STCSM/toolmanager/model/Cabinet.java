package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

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

    /** Endereço IP do armário físico (Raspberry Pi).
     *  Usado pelo backend para enviar comandos remotos (ex: trancagem).
     *  Pode ser null se o armário ainda não tiver IP atribuído.
     */
    @Column
    private String ipAddress;

    @Column
    private LocalDateTime lastHeartbeat;

    public enum NetworkStatus { ONLINE, OFFLINE }
}