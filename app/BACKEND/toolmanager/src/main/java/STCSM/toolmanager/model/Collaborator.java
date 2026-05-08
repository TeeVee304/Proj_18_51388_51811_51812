package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "collaborator")
public class Collaborator {

    @Id
    private String id;

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @Column(unique = true)
    private String username;

    // BCrypt hash — stored via seed or registration endpoint
    @Column
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private Boolean suspended;

    /**
     * TECHNICIAN — Accesses cabinets via HMAC-signed hardware events only.
     * SUPERVISOR  — Full Dashboard access, manages tools/cabinets/users.
     */
    public enum Role { TECHNICIAN, SUPERVISOR }
}