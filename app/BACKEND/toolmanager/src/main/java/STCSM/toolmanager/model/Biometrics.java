package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "biometrics")
public class Biometrics extends AuthMethod {

    @Column(nullable = false)
    private String templateHash;
}
