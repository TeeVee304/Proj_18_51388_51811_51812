package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "shift_assignment")
public class ShiftAssignment {

    @EmbeddedId
    private ShiftAssignmentID id;

    @ManyToOne
    @MapsId("employeeId")
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @ManyToOne
    @MapsId("shiftId")
    @JoinColumn(name = "shift_id", nullable = false)
    private Shift shift;
}
