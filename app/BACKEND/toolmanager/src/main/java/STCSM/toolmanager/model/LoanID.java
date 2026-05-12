package STCSM.toolmanager.model;

import jakarta.persistence.Embeddable;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;

@Data
@Embeddable
public class LoanID implements Serializable {
    private String toolId;
    private String collaboratorId;
    private LocalDateTime withdrawalDate;
}
