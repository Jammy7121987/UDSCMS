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
    @Column(name = "permissionid")
    private UUID permissionId;

    @Column(name = "permissionname", nullable = false, unique = true)
    private String permissionName;

    @Column(name = "description")
    private String description;

    @PrePersist
    public void prePersist() {
        if (permissionId == null) {
            permissionId = UUID.randomUUID();
        }
    }
}
