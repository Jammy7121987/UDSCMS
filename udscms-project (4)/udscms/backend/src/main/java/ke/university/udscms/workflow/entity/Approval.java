package ke.university.udscms.workflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Officer decision recorded against a workflow task (UDSCMS-010 Section 5).
 */
@Entity
@Table(name = "APPROVAL")
@Getter
@Setter
@NoArgsConstructor
public class Approval {

    @Id
    @Column(name = "approvalid")
    private UUID approvalId;

    @Column(name = "taskid", nullable = false, unique = true)
    private UUID taskId;

    @Column(name = "officerid", nullable = false)
    private UUID officerId;

    /** APPROVED, REJECTED */
    @Column(name = "decision", nullable = false)
    private String decision;

    @Column(name = "decisiondate")
    private LocalDateTime decisionDate;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @PrePersist
    public void prePersist() {
        if (approvalId == null) {
            approvalId = UUID.randomUUID();
        }
        if (decisionDate == null) {
            decisionDate = LocalDateTime.now();
        }
    }
}
