package STCSM.toolmanager.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Data transfer object representing a clearance report.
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
