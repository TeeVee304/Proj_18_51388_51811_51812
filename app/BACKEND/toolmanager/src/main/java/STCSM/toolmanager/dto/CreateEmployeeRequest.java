package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Employee.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * DTO containing data required to register a new employee.
 *
 * @param id Unique identifier to assign
 * @param firstName First name
 * @param lastName Last name
 * @param role Assigned role
 * @param suspended Initial suspension status
 */
public record CreateEmployeeRequest(
    @NotBlank(message = "ID is required") String id,
    @NotBlank(message = "First name is required") String firstName,
    @NotBlank(message = "Last name is required") String lastName,
    @NotNull(message = "Role is required") Role role,
    @NotNull(message = "Suspended status is required") Boolean suspended
) {}
