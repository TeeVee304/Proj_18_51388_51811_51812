package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;


/**
 * DB entity modeling a tool's physical allocation to a specific cabinet.
 */
@Data
@Entity
@Table(name = "allocation")
public class Allocation {

    /**
     * Composite identifier for the allocation.
     */
    @EmbeddedId
    private AllocationID id;

    /**
     * Tool allocated to the cabinet.
     */
    @ManyToOne
    @MapsId("toolId")
    @JoinColumn(name = "tool_id", nullable = false)
    private Tool tool;

    /**
     * Cabinet where the tool is allocated.
     */
    @ManyToOne
    @MapsId("cabinetId")
    @JoinColumn(name = "cabinet_id", nullable = false)
    private Cabinet cabinet;

    /**
     * Date and time when the allocation was terminated. Null if currently allocated.
     */
    private LocalDateTime exitDate;
}
