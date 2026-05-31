package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Employee.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Data transfer object for creating a new employee.
 */
public record CreateEmployeeRequest(
    @NotBlank(message = "ID is required") String id,
    @NotBlank(message = "First name is required") String firstName,
    @NotBlank(message = "Last name is required") String lastName,
    @NotBlank(message = "Username is required") String username,
    @NotBlank(message = "Password is required") String password,
    @NotNull(message = "Role is required") Role role,
    @NotNull(message = "Suspended status is required") Boolean suspended
) {}
