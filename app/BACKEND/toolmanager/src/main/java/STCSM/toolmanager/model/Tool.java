package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "tool")
public class Tool {

    @Id
    private String id;

    @Column(nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ToolStatus currentStatus;

    @Column(nullable = false)
    private LocalDateTime lastUpdated;

    public enum ToolStatus { IN_CABINET, IN_USE, MISSING }
}
