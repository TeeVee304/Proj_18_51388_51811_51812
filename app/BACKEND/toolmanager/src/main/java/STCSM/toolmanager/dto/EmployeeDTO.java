package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Employee;

/**
 * Filtra a representação do Employee para não expor a password na API REST.
 */
public record EmployeeDTO(
        String id,
        String firstName,
        String lastName,
        String username,
        Employee.Role role,
        Boolean suspended
) {
    public static EmployeeDTO from(Employee e) {
        return new EmployeeDTO(
                e.getId(), e.getFirstName(), e.getLastName(),
                e.getUsername(), e.getRole(), e.getSuspended()
        );
    }
}
