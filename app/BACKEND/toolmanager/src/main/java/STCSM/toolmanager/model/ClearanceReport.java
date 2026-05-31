package STCSM.toolmanager.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents a report for a clearance check.
 */
@Entity
@Table(name = "clearance_reports")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClearanceReport {

    @Id
    private String id;
    private String cabinetId;
    private LocalDateTime generatedAt;
    private String generatedBy;
    private boolean cleared;
    private int totalAllocated;
    private int missingToolsCount;

    /**
     * Creates a new ClearanceReport.
     *
     * @param cabinetId The ID of the cabinet.
     * @param generatedBy The user who generated the report.
     * @param cleared Whether the cabinet is cleared.
     * @param totalAllocated The total number of tools allocated.
     * @param missingToolsCount The number of missing tools.
     * @return The created ClearanceReport.
     */
    public static ClearanceReport create(String cabinetId, String generatedBy, boolean cleared, int totalAllocated, int missingToolsCount) {
        return new ClearanceReport(
                UUID.randomUUID().toString(),
                cabinetId,
                LocalDateTime.now(),
                generatedBy,
                cleared,
                totalAllocated,
                missingToolsCount
        );
    }
}
