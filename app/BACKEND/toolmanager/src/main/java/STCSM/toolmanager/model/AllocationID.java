package STCSM.toolmanager.model;

import jakarta.persistence.Embeddable;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Composite ID for an Allocation.
 */
@Data
@Embeddable
public class AllocationID implements Serializable {
    private String toolId;
    private String cabinetId;
    private LocalDateTime entryDate;
}
