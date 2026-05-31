package STCSM.toolmanager.dto;

import java.util.List;

/**
 * Data transfer object for employee clearance status.
 */
public record EmployeeClearanceDTO(String employeeId, boolean canExit, List<PendingReturnDTO> pendingReturns) {}
