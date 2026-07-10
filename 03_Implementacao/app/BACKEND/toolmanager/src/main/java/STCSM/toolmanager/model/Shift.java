package STCSM.toolmanager.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalTime;


/**
 * DB entity defining a standard work shift period.
 */
@Data
@Entity
@Table(name = "shift")
public class Shift {

    /**
     * Unique identifier for the shift.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /**
     * Descriptive name of the shift (e.g., "Morning", "Night").
     */
    @NotBlank(message = "designation is required")
    @Column(nullable = false)
    private String designation;

    /**
     * Start time of the shift.
     */
    @NotNull(message = "startTime is required")
    @Column(nullable = false)
    private LocalTime startTime;

    /**
     * End time of the shift.
     */
    @NotNull(message = "endTime is required")
    @Column(nullable = false)
    private LocalTime endTime;
}
