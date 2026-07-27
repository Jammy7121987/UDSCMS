package ke.university.udscms.clearance.entity;

import jakarta.persistence.*;
import ke.university.udscms.student.entity.GraduationCohort;
import ke.university.udscms.student.entity.Student;
import ke.university.udscms.workflow.entity.WorkflowDefinition;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Student clearance request (UDSCMS-010 Section 5, BR-003: only one active
 * request per student per cohort â€” enforced by the UQ_CR_STUDENT_COHORT_ACTIVE
 * unique constraint and re-validated in ClearanceService).
 */
@Entity
@Table(name = "CLEARANCE_REQUEST")
@Getter
@Setter
@NoArgsConstructor
public class ClearanceRequest {

    @Id
    @Column(name = "REQUESTID")
    private UUID requestId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STUDENTID", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COHORTID", nullable = false)
    private GraduationCohort cohort;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "WORKFLOWID", nullable = false)
    private WorkflowDefinition workflow;

    @Column(name = "REQUESTDATE")
    private LocalDateTime requestDate;

    /** DRAFT, SUBMITTED, DEPARTMENT_REVIEW, FINANCE_REVIEW, REGISTRAR_REVIEW, CLEARED, REJECTED, ARCHIVED */
    @Column(name = "CURRENTSTATE", nullable = false)
    private String currentState = "SUBMITTED";

    @Column(name = "PROGRESS", nullable = false)
    private Integer progress = 0;

    /** ACTIVE, REJECTED, COMPLETED */
    @Column(name = "STATUS", nullable = false)
    private String status = "ACTIVE";

    @Column(name = "COMPLETEDDATE")
    private LocalDateTime completedDate;

    @PrePersist
    public void prePersist() {
        if (requestId == null) {
            requestId = UUID.randomUUID();
        }
        if (requestDate == null) {
            requestDate = LocalDateTime.now();
        }
    }
}
