package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * Entidade que representa um Smart Cabinet (Armário Inteligente) no domínio do sistema.
 * Mapeia o estado físico, configurações de rede e capacidade de armazenamento.
 */
@Data
@Entity
@Table(name = "cabinet")
public class Cabinet {

    /**
     * Identificador único do armário.
     */
    @Id
    private String id;

    /**
     * Localização física do armário (ex.: Hangar, Zona).
     */
    @Column(nullable = false)
    private String location;

    /**
     * Endereço MAC do dispositivo controlador do armário.
     */
    @Column(nullable = false)
    private String macAddress;

    /**
     * Capacidade máxima de ferramentas alocáveis ao armário.
     */
    @Column(nullable = false)
    private Integer capacity;

    /**
     * Estado de conetividade atual do armário na rede.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NetworkStatus networkStatus;

    /**
     * Endereço IP atribuído ao armário físico (Raspberry Pi).
     * Utilizado para a submissão de comandos remotos (ex.: trancagem física).
     */
    @Column
    private String ipAddress;

    /**
     * Registo temporal do último sinal de atividade (heartbeat) recebido.
     * Utilizado pela monitorização de concetividade.
     */
    @Column
    private LocalDateTime lastHeartbeat;

    /**
     * Enumeração dos estados de conetividade possíveis.
     */
    public enum NetworkStatus { 
        ONLINE, 
        OFFLINE 
    }
}