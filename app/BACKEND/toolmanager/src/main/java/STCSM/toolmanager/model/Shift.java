package STCSM.toolmanager.model;

import jakarta.persistence.*;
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
    @Column(nullable = false)
    private String designation;

    /**
     * Start time of the shift.
     */
    @Column(nullable = false)
    private LocalTime startTime;

    /**
     * End time of the shift.
     */
    @Column(nullable = false)
    private LocalTime endTime;
}
