package STCSM.toolmanager.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Embeddable
public class ShiftScheduleID implements Serializable {
    
    @Column(name = "employee_id")
    private String employeeId;

    @Column(name = "shift_id")
    private Integer shiftId;

    @Column(name = "assignment_date")
    private LocalDate assignmentDate;
}
