package ke.university.udscms.administration.entity;

import jakarta.persistence.*;
import ke.university.udscms.common.entity.AuditableEntity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Entity
@Table(name = "PROGRAMME")
@Getter
@Setter
@NoArgsConstructor
public class Programme extends AuditableEntity {

    @Id
    @Column(name = "PROGRAMMEID")
    private UUID programmeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DEPARTMENTID", nullable = false)
    private Department department;

    @Column(name = "PROGRAMMECODE", unique = true)
    private String programmeCode;

    @Column(name = "PROGRAMMENAME", nullable = false)
    private String programmeName;

    @Column(name = "LEVEL")
    private String level;

    @Column(name = "DURATION")
    private Integer duration;

    @Column(name = "STATUS", nullable = false)
    private String status = "ACTIVE";

    @PrePersist
    public void prePersist() {
        if (programmeId == null) {
            programmeId = UUID.randomUUID();
        }
    }
}
