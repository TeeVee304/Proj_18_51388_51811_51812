package stcsm.dto;

import java.util.List;

public record ExitClearanceResponseDTO(String collaboratorId, boolean canExit, List<PendingReturnDTO> pendingReturns) {}
