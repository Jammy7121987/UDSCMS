package ke.university.udscms.workflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * A running instance of a workflow definition for one clearance request
 * (UDSCMS-008 Section 4 state machine: DEPARTMENT_REVIEW -> FINANCE_REVIEW
 * -> REGISTRAR_REVIEW -> CLEARED / REJECTED).
 */
@Entity
@Table(name = "WORKFLOW_INSTANCE")
@Getter
@Setter
@NoArgsConstructor
public class WorkflowInstance {

    @Id
    @Column(name = "instanceid")
    private UUID instanceId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflowid", nullable = false)
    private WorkflowDefinition workflow;

    @Column(name = "requestid", nullable = false, unique = true)
    private UUID requestId;

    @Column(name = "currentstep")
    private UUID currentStep;

    /** DEPARTMENT_REVIEW, FINANCE_REVIEW, REGISTRAR_REVIEW, CLEARED, REJECTED */
    @Column(name = "currentstate", nullable = false)
    private String currentState = "DEPARTMENT_REVIEW";

    @Column(name = "startedat")
    private LocalDateTime startedAt;

    @Column(name = "completedat")
    private LocalDateTime completedAt;

    @PrePersist
    public void prePersist() {
        if (instanceId == null) {
            instanceId = UUID.randomUUID();
        }
        if (startedAt == null) {
            startedAt = LocalDateTime.now();
        }
    }
}
