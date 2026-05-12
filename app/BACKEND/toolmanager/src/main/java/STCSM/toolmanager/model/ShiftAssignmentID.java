package STCSM.toolmanager.model;

import jakarta.persistence.Embeddable;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDate;

@Data
@Embeddable
public class ShiftAssignmentID implements Serializable {
    private String collaboratorId;
    private Integer shiftId;
    private LocalDate assignmentDate;
}
