package STCSM.toolmanager.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.SQLRestriction;
import java.time.LocalDateTime;


/**
 * DB entity modeling a system user or staff member.
 */
@Data
@Entity
@Table(name = "employee")
@SQLRestriction("deleted_at IS NULL")
public class Employee {

    /**
     * Unique identifier for the employee.
     */
    @Id
    private String id;

    /**
     * First name of the employee.
     */
    @Column(nullable = false)
    private String firstName;

    /**
     * Last name of the employee.
     */
    @Column(nullable = false)
    private String lastName;

    /**
     * Unique login username.
     */
    @Column(unique = true)
    private String username;

    /**
     * Encrypted login password.
     */
    @JsonIgnore
    @Column
    private String password;

    /**
     * Assigned role determining system permissions.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    /**
     * Flag indicating if the employee's access is suspended.
     */
    @Column(nullable = false)
    private Boolean suspended;

    
    /**
     * Timestamp indicating when the employee was soft-deleted.
     */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    /**
     * Defines access and privilege levels for an employee.
     */
    public enum Role { TECHNICIAN, SUPERVISOR, ADMIN }
}
