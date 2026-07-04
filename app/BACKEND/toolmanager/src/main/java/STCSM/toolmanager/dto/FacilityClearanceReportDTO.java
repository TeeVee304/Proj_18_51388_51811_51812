package STCSM.toolmanager.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Facility-wide clearance report. Aggregates the inventory state of every
 * active cabinet into a single release verdict — the snapshot that answers
 * "can the aircraft be released to service" from a tool-accountability (FOD)
 * standpoint.
 *
 * The verdict is deterministic: the facility is {@code cleared} only when zero
 * tools are unaccounted for across all cabinets, in line with the full tool
 * accountability required by EASA Part-145 (145.A.48) and FOD-prevention
 * guidance such as NAS412 / AS9100.
 *
 * @param id              Unique report identifier
 * @param generatedAt     Timestamp when the report was generated
 * @param generatedBy     User who generated the report
 * @param cleared         Overall verdict — true only when totalMissing == 0
 * @param totalCabinets   Number of active cabinets inspected
 * @param cabinetsCleared Number of cabinets with all tools accounted for
 * @param totalAllocated  Total tools allocated across all cabinets
 * @param totalMissing    Total tools unaccounted for across all cabinets
 * @param cabinets        Per-cabinet breakdown
 */
public record FacilityClearanceReportDTO(
        String id,
        LocalDateTime generatedAt,
        String generatedBy,
        boolean cleared,
        int totalCabinets,
        int cabinetsCleared,
        int totalAllocated,
        int totalMissing,
        List<CabinetClearanceDTO> cabinets
) {}
