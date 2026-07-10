package STCSM.toolmanager.model;

import jakarta.persistence.Embeddable;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;


/**
 * Composite key for the Loan entity.
 */
@Data
@Embeddable
public class LoanID implements Serializable {
    /**
     * Unique identifier of the borrowed tool.
     */
    private String toolId;

    /**
     * Unique identifier of the borrowing employee.
     */
    private String employeeId;

    /**
     * Date and time when the tool was withdrawn.
     */
    private LocalDateTime withdrawalDate;
}
