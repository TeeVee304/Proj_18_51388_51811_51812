package STCSM.toolmanager.dto;

import java.util.List;

public record CollaboratorClearanceDTO(String collaboratorId, boolean canExit, List<PendingReturnDTO> pendingReturns) {}
