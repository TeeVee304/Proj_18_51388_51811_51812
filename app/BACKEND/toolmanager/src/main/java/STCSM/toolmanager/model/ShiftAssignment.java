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
    @MapsId("collaboratorId")
    @JoinColumn(name = "collaborator_id", nullable = false)
    private Collaborator collaborator;

    @ManyToOne
    @MapsId("shiftId")
    @JoinColumn(name = "shift_id", nullable = false)
    private Shift shift;
}
