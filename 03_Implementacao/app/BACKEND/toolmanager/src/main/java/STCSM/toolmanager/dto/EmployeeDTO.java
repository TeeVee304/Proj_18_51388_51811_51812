package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Employee;

/**
 * DTO for transferring employee state data.
 *
 * @param id Unique identifier of the employee
 * @param firstName First name
 * @param lastName Last name
 * @param username Login username
 * @param role Assigned role
 * @param suspended Suspension status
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
     * Maps an Employee entity to its corresponding DTO.
     *
     * @param e Source employee entity
     * @return Mapped employee DTO
     */
    public static EmployeeDTO from(Employee e) {
        return new EmployeeDTO(
                e.getId(), e.getFirstName(), e.getLastName(),
                e.getUsername(), e.getRole(), e.getSuspended()
        );
    }
}
