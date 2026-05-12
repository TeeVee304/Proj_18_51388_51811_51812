package STCSM.toolmanager.dto;

import java.util.List;

public record ClearanceReportDTO(String cabinetId, boolean cleared, int totalAllocated, List<MissingToolDTO> missingTools) {}
