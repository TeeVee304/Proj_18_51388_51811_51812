package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.SQLRestriction;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "collaborator")
@SQLRestriction("deleted_at IS NULL")
public class Collaborator {

    @Id
    private String id;

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false)
    private Boolean suspended;

    /**
     * Preenchido no momento de uma remoção lógica (soft delete).
     * NULL indica que o colaborador está ativo no sistema.
     */
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    public enum Role { TECHNICIAN, SUPERVISOR }
}
