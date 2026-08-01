package ke.university.udscms.workflow.entity;

import jakarta.persistence.*;
import ke.university.udscms.administration.entity.Department;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/**
 * A single approval stage within a workflow definition (UDSCMS-008
 * Section 7). Steps sharing the same ParallelGroup execute concurrently;
 * SequenceNo governs ordering between groups (FR-024/FR-025/FR-026).
 */
@Entity
@Table(name = "WORKFLOW_STEP")
@Getter
@Setter
@NoArgsConstructor
public class WorkflowStep {

    @Id
    @Column(name = "stepid")
    private UUID stepId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflowid", nullable = false)
    private WorkflowDefinition workflow;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "departmentid", nullable = false)
    private Department department;

    @Column(name = "stepname", nullable = false)
    private String stepName;

    @Column(name = "sequenceno", nullable = false)
    private Integer sequenceNo;

    @Column(name = "parallelgroup")
    private Integer parallelGroup;

    @Column(name = "required")
    private Boolean required = true;

    @Column(name = "slahours", nullable = false)
    private Integer slaHours = 24;

    @PrePersist
    public void prePersist() {
        if (stepId == null) {
            stepId = UUID.randomUUID();
        }
    }
}
