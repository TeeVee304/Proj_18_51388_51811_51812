package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;


/**
 * DB entity capturing the checkout state of a tool to a specific employee.
 */
@Data
@Entity
@Table(name = "loan")
public class Loan {

    /**
     * Composite identifier for the loan.
     */
    @EmbeddedId
    private LoanID id;

    /**
     * The borrowed tool.
     */
    @ManyToOne
    @MapsId("toolId")
    @JoinColumn(name = "tool_id", nullable = false)
    private Tool tool;

    /**
     * The employee who borrowed the tool.
     */
    @ManyToOne
    @MapsId("employeeId")
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    /**
     * Date and time when the tool was returned. Null if still borrowed.
     */
    private LocalDateTime returnDate;
}
