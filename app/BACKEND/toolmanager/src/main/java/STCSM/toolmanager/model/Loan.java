package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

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
    @MapsId("collaboratorId")
    @JoinColumn(name = "collaborator_id", nullable = false)
    private Collaborator collaborator;

    private LocalDateTime returnDate;
}
