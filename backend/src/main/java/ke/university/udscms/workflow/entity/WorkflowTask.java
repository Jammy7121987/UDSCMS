package ke.university.udscms.workflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * An individual approval task within a workflow instance (UDSCMS-008
 * Section 11 Task Lifecycle: Created -> Assigned -> Opened -> Under
 * Review -> Approved/Rejected -> Completed).
 */
@Entity
@Table(name = "WORKFLOW_TASK")
@Getter
@Setter
@NoArgsConstructor
public class WorkflowTask {

    @Id
    @Column(name = "TASKID")
    private UUID taskId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "INSTANCEID", nullable = false)
    private WorkflowInstance instance;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STEPID", nullable = false)
    private WorkflowStep step;

    @Column(name = "ASSIGNEDUSERID")
    private UUID assignedUserId;

    /** CREATED, ASSIGNED, PENDING, APPROVED, REJECTED */
    @Column(name = "STATUS", nullable = false)
    private String status = "PENDING";

    @Column(name = "ASSIGNEDDATE")
    private LocalDateTime assignedDate;

    @Column(name = "STARTEDDATE")
    private LocalDateTime startedDate;

    @Column(name = "COMPLETEDDATE")
    private LocalDateTime completedDate;

    @Column(name = "REMARKS", columnDefinition = "TEXT")
    private String remarks;

    @PrePersist
    public void prePersist() {
        if (taskId == null) {
            taskId = UUID.randomUUID();
        }
        if (assignedDate == null) {
            assignedDate = LocalDateTime.now();
        }
    }
}
