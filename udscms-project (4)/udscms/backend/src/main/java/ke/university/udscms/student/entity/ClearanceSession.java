package ke.university.udscms.student.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Clearance Session (UC-004 Create Clearance Session, FR-008/FR-009).
 * A cohort's clearance window must be OPEN for students to submit requests.
 */
@Entity
@Table(name = "CLEARANCE_SESSION")
@Getter
@Setter
@NoArgsConstructor
public class ClearanceSession {

    @Id
    @Column(name = "sessionid")
    private UUID sessionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cohortid", nullable = false)
    private GraduationCohort cohort;

    @Column(name = "opendate")
    private LocalDateTime openDate;

    @Column(name = "closedate")
    private LocalDateTime closeDate;

    /** OPEN, CLOSED */
    @Column(name = "status", nullable = false)
    private String status = "CLOSED";

    @Column(name = "createdat")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (sessionId == null) {
            sessionId = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
