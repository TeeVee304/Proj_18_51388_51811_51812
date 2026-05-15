package STCSM.toolmanager.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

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
