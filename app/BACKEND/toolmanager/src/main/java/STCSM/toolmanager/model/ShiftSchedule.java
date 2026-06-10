package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "shift_schedule")
public class ShiftSchedule {

    @EmbeddedId
    private ShiftScheduleID id;

    @ManyToOne
    @MapsId("employeeId")
    @JoinColumn(name = "employee_id")
    private Employee employee;

    @ManyToOne
    @MapsId("shiftId")
    @JoinColumn(name = "shift_id")
    private Shift shift;

}
