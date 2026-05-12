package STCSM.toolmanager.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Entity
@Table(name = "rfid_card")
public class RFIDCard extends AuthMethod {

    @Column(nullable = false)
    private String cardUid;
}
