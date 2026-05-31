package STCSM.toolmanager.model;

import jakarta.persistence.Embeddable;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Composite ID for a Loan.
 */
@Data
@Embeddable
public class LoanID implements Serializable {
    private String toolId;
    private String employeeId;
    private LocalDateTime withdrawalDate;
}
