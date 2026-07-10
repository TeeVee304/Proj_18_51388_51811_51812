package STCSM.toolmanager.model;

import jakarta.persistence.Embeddable;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;


/**
 * Composite key for the Allocation entity.
 */
@Data
@Embeddable
public class AllocationID implements Serializable {
    /**
     * Unique identifier of the tool.
     */
    private String toolId;

    /**
     * Unique identifier of the cabinet.
     */
    private String cabinetId;

    /**
     * Date and time when the tool was entered into the cabinet.
     */
    private LocalDateTime entryDate;
}
