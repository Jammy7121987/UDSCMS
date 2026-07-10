package ke.university.udscms.workflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Configurable workflow definition (UDSCMS-008 Section 3/18). Workflow
 * definitions are version-controlled: existing instances keep using the
 * version under which they were created; new requests use the latest
 * published (Active) version (BR-012, FR-023, FR-028).
 */
@Entity
@Table(name = "WORKFLOW_DEFINITION")
@Getter
@Setter
@NoArgsConstructor
public class WorkflowDefinition {

    @Id
    @Column(name = "WORKFLOWID")
    private UUID workflowId;

    @Column(name = "WORKFLOWNAME", nullable = false)
    private String workflowName;

    @Column(name = "VERSION", nullable = false)
    private Integer version;

    /** DRAFT, PUBLISHED, ARCHIVED */
    @Column(name = "STATUS", nullable = false)
    private String status = "DRAFT";

    @Column(name = "ACTIVE")
    private Boolean active = false;

    @Column(name = "PUBLISHEDDATE")
    private LocalDateTime publishedDate;

    @Column(name = "CREATEDAT")
    private LocalDateTime createdAt;

    @Column(name = "CREATEDBY")
    private UUID createdBy;

    @OneToMany(mappedBy = "workflow", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sequenceNo ASC")
    private List<WorkflowStep> steps = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        if (workflowId == null) {
            workflowId = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
