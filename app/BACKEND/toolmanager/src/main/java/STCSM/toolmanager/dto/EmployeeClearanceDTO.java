package STCSM.toolmanager.dto;

import java.util.List;

public record EmployeeClearanceDTO(String employeeId, boolean canExit, List<PendingReturnDTO> pendingReturns) {}
