package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Employee;

/**
 * Data transfer object representing an employee.
 */
public record EmployeeDTO(
        String id,
        String firstName,
        String lastName,
        String username,
        Employee.Role role,
        Boolean suspended
) {
    /**
     * Converts an Employee model to an EmployeeDTO.
     *
     * @param e The Employee model to convert.
     * @return The resulting EmployeeDTO.
     */
    public static EmployeeDTO from(Employee e) {
        return new EmployeeDTO(
                e.getId(), e.getFirstName(), e.getLastName(),
                e.getUsername(), e.getRole(), e.getSuspended()
        );
    }
}
