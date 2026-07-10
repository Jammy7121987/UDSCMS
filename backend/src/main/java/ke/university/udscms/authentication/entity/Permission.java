package ke.university.udscms.authentication.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "PERMISSION")
@Getter
@Setter
@NoArgsConstructor
public class Permission {

    @Id
    @Column(name = "PERMISSIONID")
    private UUID permissionId;

    @Column(name = "PERMISSIONNAME", nullable = false, unique = true)
    private String permissionName;

    @Column(name = "DESCRIPTION")
    private String description;

    @PrePersist
    public void prePersist() {
        if (permissionId == null) {
            permissionId = UUID.randomUUID();
        }
    }
}
