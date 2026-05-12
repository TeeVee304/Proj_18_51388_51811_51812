package STCSM.toolmanager.dto;

import java.util.List;

public record CabinetClearanceDTO(String cabinetId, boolean cleared, int totalAllocated, List<MissingToolDTO> missingTools) {}
