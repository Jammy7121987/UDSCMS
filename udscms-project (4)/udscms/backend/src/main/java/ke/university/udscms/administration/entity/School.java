package ke.university.udscms.administration.entity;

import jakarta.persistence.*;
import ke.university.udscms.common.entity.AuditableEntity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "SCHOOL")
@Getter
@Setter
@NoArgsConstructor
public class School extends AuditableEntity {

    @Id
    @Column(name = "schoolid")
    private UUID schoolId;

    @Column(name = "schoolcode", nullable = false, unique = true)
    private String schoolCode;

    @Column(name = "schoolname", nullable = false)
    private String schoolName;

    @Column(name = "status", nullable = false)
    private String status = "ACTIVE";

    @PrePersist
    public void prePersist() {
        if (schoolId == null) {
            schoolId = UUID.randomUUID();
        }
    }
}
