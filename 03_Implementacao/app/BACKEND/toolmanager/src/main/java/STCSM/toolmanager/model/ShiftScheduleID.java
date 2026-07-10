package STCSM.toolmanager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * Composite key for the ShiftSchedule entity.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class ShiftScheduleID implements Serializable {
    /**
     * Unique identifier of the assigned employee.
     */
    @Column(name = "employee_id")
    private String employeeId;

    /**
     * Unique identifier of the assigned shift.
     */
    @Column(name = "shift_id")
    private Integer shiftId;

    /**
     * Date for which the shift is assigned.
     */
    @Column(name = "assignment_date")
    private LocalDate assignmentDate;
}
