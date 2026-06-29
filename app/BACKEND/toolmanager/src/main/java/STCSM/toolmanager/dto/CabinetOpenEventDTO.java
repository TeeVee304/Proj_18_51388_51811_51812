package STCSM.toolmanager.dto;

import lombok.Data;

/**
 * DTO carrying data when a cabinet is opened by an employee.
 */
@Data
public class CabinetOpenEventDTO {
    /**
     * Identifier of the employee who opened the cabinet.
     */
    private String employeeId;
}
