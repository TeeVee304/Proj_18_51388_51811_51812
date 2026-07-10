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
 * DB entity storing clearance audit reports for cabinets.
 */
@Entity
@Table(name = "clearance_reports")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ClearanceReport {

    /**
     * Unique identifier for the clearance report.
     */
    @Id
    private String id;

    /**
     * Target cabinet identifier.
     */
    private String cabinetId;

    /**
     * Timestamp of report generation.
     */
    private LocalDateTime generatedAt;

    /**
     * User who generated the report.
     */
    private String generatedBy;

    /**
     * Indicates if the cabinet is fully cleared.
     */
    private boolean cleared;

    /**
     * Total number of tools allocated to the cabinet.
     */
    private int totalAllocated;

    /**
     * Number of missing tools during clearance.
     */
    private int missingToolsCount;

    
    /**
     * Instantiates a new clearance report with a generated UUID and current timestamp.
     *
     * @param cabinetId Target cabinet identifier
     * @param generatedBy User generating the report
     * @param cleared Indicates if the cabinet is fully cleared
     * @param totalAllocated Total tools allocated
     * @param missingToolsCount Count of missing tools
     * @return Initialized clearance report instance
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
