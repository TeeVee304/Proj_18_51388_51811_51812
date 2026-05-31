package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Employee.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Data transfer object for updating an employee.
 */
public record UpdateEmployeeRequest(
    @NotBlank(message = "First name is required") String firstName,
    @NotBlank(message = "Last name is required") String lastName,
    @NotBlank(message = "Username is required") String username,
    String password, // Optional on update
    @NotNull(message = "Role is required") Role role,
    @NotNull(message = "Suspended status is required") Boolean suspended
) {}
