package STCSM.toolmanager.dto;

import java.util.List;

public record ExitClearanceResponseDTO(String collaboratorId, boolean canExit, List<PendingReturnDTO> pendingReturns) {}
