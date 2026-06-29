package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;

/**
 * DB entity linking an employee to a specific work shift.
 */
@Data
@Entity
@Table(name = "shift_schedule")
public class ShiftSchedule {

    /**
     * Composite identifier for the shift schedule assignment.
     */
    @EmbeddedId
    private ShiftScheduleID id;

    /**
     * The assigned employee.
     */
    @ManyToOne
    @MapsId("employeeId")
    @JoinColumn(name = "employee_id")
    private Employee employee;

    /**
     * The assigned shift.
     */
    @ManyToOne
    @MapsId("shiftId")
    @JoinColumn(name = "shift_id")
    private Shift shift;

}
