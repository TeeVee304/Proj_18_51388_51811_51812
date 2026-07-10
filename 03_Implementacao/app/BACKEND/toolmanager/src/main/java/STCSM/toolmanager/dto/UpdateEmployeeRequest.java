package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Employee.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * DTO containing data required to update an existing employee.
 *
 * @param firstName Updated first name
 * @param lastName Updated last name
 * @param username Updated login username
 * @param password Updated login password (optional)
 * @param role Updated role assignment
 * @param suspended Updated suspension status
 */
public record UpdateEmployeeRequest(
    @NotBlank(message = "First name is required") String firstName,
    @NotBlank(message = "Last name is required") String lastName,
    @NotBlank(message = "Username is required") String username,
    String password, 
    @NotNull(message = "Role is required") Role role,
    @NotNull(message = "Suspended status is required") Boolean suspended
) {}
