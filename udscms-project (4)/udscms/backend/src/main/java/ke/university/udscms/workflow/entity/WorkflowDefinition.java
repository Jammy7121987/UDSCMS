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
    @Column(name = "workflowid")
    private UUID workflowId;

    @Column(name = "workflowname", nullable = false)
    private String workflowName;

    @Column(name = "version", nullable = false)
    private Integer version;

    /** DRAFT, PUBLISHED, ARCHIVED */
    @Column(name = "status", nullable = false)
    private String status = "DRAFT";

    @Column(name = "active")
    private Boolean active = false;

    @Column(name = "publisheddate")
    private LocalDateTime publishedDate;

    @Column(name = "createdat")
    private LocalDateTime createdAt;

    @Column(name = "createdby")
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
