package STCSM.toolmanager.dto;

import java.util.List;

/**
 * DTO describing the clearance status of a single cabinet within a
 * facility-wide clearance report.
 *
 * @param cabinetId      Identifier of the cabinet
 * @param location       Human-readable cabinet location
 * @param cleared        True if every allocated tool is accounted for (IN_CABINET)
 * @param totalAllocated Number of tools allocated to the cabinet
 * @param missingTools   Tools allocated to the cabinet that are not IN_CABINET
 */
public record CabinetClearanceDTO(
        String cabinetId,
        String location,
        boolean cleared,
        int totalAllocated,
        List<MissingToolDTO> missingTools
) {}
