package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.SQLRestriction;
import java.time.LocalDateTime;

/**
 * Represents an employee in the system.
 */
@Data
@Entity
@Table(name = "employee")
@SQLRestriction("deleted_at IS NULL")
public class Employee {

    @Id
    private String id;

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @Column(unique = true)
    private String username;

    @Column
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private Boolean suspended;

    /**
     * Filled in at the time of a logical removal (soft delete).
     * NULL indicates that the employee is active in the system.
     */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    public enum Role { TECHNICIAN, SUPERVISOR, ADMIN }
}
