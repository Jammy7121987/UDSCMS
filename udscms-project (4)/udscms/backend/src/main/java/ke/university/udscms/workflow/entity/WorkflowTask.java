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
    @Column(name = "taskid")
    private UUID taskId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "instanceid", nullable = false)
    private WorkflowInstance instance;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stepid", nullable = false)
    private WorkflowStep step;

    @Column(name = "assigneduserid")
    private UUID assignedUserId;

    /** CREATED, ASSIGNED, PENDING, APPROVED, REJECTED */
    @Column(name = "status", nullable = false)
    private String status = "PENDING";

    @Column(name = "assigneddate")
    private LocalDateTime assignedDate;

    @Column(name = "starteddate")
    private LocalDateTime startedDate;

    @Column(name = "completeddate")
    private LocalDateTime completedDate;

    @Column(name = "remarks", columnDefinition = "TEXT")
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
