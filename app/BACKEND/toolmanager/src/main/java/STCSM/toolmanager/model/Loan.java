package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * Represents a loan of a Tool to an Employee.
 */
@Data
@Entity
@Table(name = "loan")
public class Loan {

    @EmbeddedId
    private LoanID id;

    @ManyToOne
    @MapsId("toolId")
    @JoinColumn(name = "tool_id", nullable = false)
    private Tool tool;

    @ManyToOne
    @MapsId("employeeId")
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    private LocalDateTime returnDate;
}
