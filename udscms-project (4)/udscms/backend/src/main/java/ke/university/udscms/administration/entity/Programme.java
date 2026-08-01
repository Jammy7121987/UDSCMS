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
    @Column(name = "programmeid")
    private UUID programmeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "departmentid", nullable = false)
    private Department department;

    @Column(name = "programmecode", unique = true)
    private String programmeCode;

    @Column(name = "programmename", nullable = false)
    private String programmeName;

    @Column(name = "level")
    private String level;

    @Column(name = "duration")
    private Integer duration;

    @Column(name = "status", nullable = false)
    private String status = "ACTIVE";

    @PrePersist
    public void prePersist() {
        if (programmeId == null) {
            programmeId = UUID.randomUUID();
        }
    }
}
