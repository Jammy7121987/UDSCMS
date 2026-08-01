package ke.university.udscms.administration.entity;

import jakarta.persistence.*;
import ke.university.udscms.common.entity.AuditableEntity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "DEPARTMENT")
@Getter
@Setter
@NoArgsConstructor
public class Department extends AuditableEntity {

    @Id
    @Column(name = "departmentid")
    private UUID departmentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schoolid", nullable = false)
    private School school;

    @Column(name = "departmentcode", unique = true)
    private String departmentCode;

    @Column(name = "departmentname", nullable = false)
    private String departmentName;

    @Column(name = "status", nullable = false)
    private String status = "ACTIVE";

    @PrePersist
    public void prePersist() {
        if (departmentId == null) {
            departmentId = UUID.randomUUID();
        }
    }
}
