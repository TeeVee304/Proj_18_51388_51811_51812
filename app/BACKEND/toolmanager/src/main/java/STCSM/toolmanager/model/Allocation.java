package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * Represents the allocation of a Tool to a Cabinet.
 */
@Data
@Entity
@Table(name = "allocation")
public class Allocation {

    @EmbeddedId
    private AllocationID id;

    @ManyToOne
    @MapsId("toolId")
    @JoinColumn(name = "tool_id", nullable = false)
    private Tool tool;

    @ManyToOne
    @MapsId("cabinetId")
    @JoinColumn(name = "cabinet_id", nullable = false)
    private Cabinet cabinet;

    private LocalDateTime exitDate;
}
