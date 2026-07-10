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
    @Column(name = "INSTANCEID")
    private UUID instanceId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "WORKFLOWID", nullable = false)
    private WorkflowDefinition workflow;

    @Column(name = "REQUESTID", nullable = false, unique = true)
    private UUID requestId;

    @Column(name = "CURRENTSTEP")
    private UUID currentStep;

    /** DEPARTMENT_REVIEW, FINANCE_REVIEW, REGISTRAR_REVIEW, CLEARED, REJECTED */
    @Column(name = "CURRENTSTATE", nullable = false)
    private String currentState = "DEPARTMENT_REVIEW";

    @Column(name = "STARTEDAT")
    private LocalDateTime startedAt;

    @Column(name = "COMPLETEDAT")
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
