package ke.university.udscms.student.entity;

import jakarta.persistence.*;
import ke.university.udscms.common.entity.AuditableEntity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Graduation Cohort (UDSCMS-002 BR-001, UDSCMS-010 Section 4).
 * Only students imported into an active cohort may submit clearance requests.
 */
@Entity
@Table(name = "GRADUATION_COHORT")
@Getter
@Setter
@NoArgsConstructor
public class GraduationCohort extends AuditableEntity {

    @Id
    @Column(name = "cohortid")
    private UUID cohortId;

    @Column(name = "academicyear", nullable = false)
    private String academicYear;

    @Column(name = "graduationname", nullable = false)
    private String graduationName;

    @Column(name = "graduationdate")
    private LocalDate graduationDate;

    @Column(name = "clearanceopendate")
    private LocalDate clearanceOpenDate;

    @Column(name = "clearanceclosedate")
    private LocalDate clearanceCloseDate;

    /** DRAFT, OPEN, CLOSED, COMPLETED */
    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @PrePersist
    public void prePersist() {
        if (cohortId == null) {
            cohortId = UUID.randomUUID();
        }
    }

    public boolean isClearanceOpen() {
        return "OPEN".equals(status);
    }
}
