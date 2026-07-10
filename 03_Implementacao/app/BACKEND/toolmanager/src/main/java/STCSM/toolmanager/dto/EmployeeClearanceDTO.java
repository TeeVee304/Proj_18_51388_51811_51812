package STCSM.toolmanager.dto;

import java.util.List;

/**
 * DTO representing an employee's clearance status upon exiting.
 *
 * @param employeeId Identifier of the employee
 * @param canExit Flag indicating whether the employee is cleared to exit
 * @param pendingReturns List of tools that need to be returned
 */
public record EmployeeClearanceDTO(String employeeId, boolean canExit, List<PendingReturnDTO> pendingReturns) {}
