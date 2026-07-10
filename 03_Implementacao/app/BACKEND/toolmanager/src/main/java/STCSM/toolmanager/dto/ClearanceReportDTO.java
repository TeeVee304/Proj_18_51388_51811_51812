package STCSM.toolmanager.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO outlining the results of a cabinet clearance check.
 *
 * @param id Unique report identifier
 * @param cabinetId Identifier of the inspected cabinet
 * @param generatedAt Timestamp when the report was created
 * @param generatedBy User who initiated the clearance
 * @param cleared Indicates if all tools were present
 * @param totalAllocated Total tools designated to the cabinet
 * @param missingTools List of tools that were missing during clearance
 */
public record ClearanceReportDTO(
        String id,
        String cabinetId,
        LocalDateTime generatedAt,
        String generatedBy,
        boolean cleared,
        int totalAllocated,
        List<MissingToolDTO> missingTools
) {}
