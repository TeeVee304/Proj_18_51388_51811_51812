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
    @Convert(converter = STCSM.toolmanager.security.PiiAttributeConverter.class)
    @Column(nullable = false)
    private String firstName;

    /**
     * Last name of the employee.
     */
    @Convert(converter = STCSM.toolmanager.security.PiiAttributeConverter.class)
    @Column(nullable = false)
    private String lastName;

    /**
     * Unique login username.
     */
    @Convert(converter = STCSM.toolmanager.security.PiiAttributeConverter.class)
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
     * When true, the employee is holding a temporary/admin-set password and must
     * choose a new one before being allowed to use the rest of the system. Nullable
     * so pre-existing rows load as "not required"; callers treat null as false.
     */
    @Column(name = "must_change_password")
    private Boolean mustChangePassword;

    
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
