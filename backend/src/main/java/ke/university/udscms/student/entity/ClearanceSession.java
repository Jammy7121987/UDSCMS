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
    @Column(name = "SESSIONID")
    private UUID sessionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COHORTID", nullable = false)
    private GraduationCohort cohort;

    @Column(name = "OPENDATE")
    private LocalDateTime openDate;

    @Column(name = "CLOSEDATE")
    private LocalDateTime closeDate;

    /** OPEN, CLOSED */
    @Column(name = "STATUS", nullable = false)
    private String status = "CLOSED";

    @Column(name = "CREATEDAT")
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
