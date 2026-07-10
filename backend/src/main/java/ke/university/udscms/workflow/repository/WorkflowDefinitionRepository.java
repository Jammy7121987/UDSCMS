package ke.university.udscms.workflow.repository;

import ke.university.udscms.workflow.entity.WorkflowDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WorkflowDefinitionRepository extends JpaRepository<WorkflowDefinition, UUID> {
    Optional<WorkflowDefinition> findFirstByWorkflowNameAndActiveTrue(String workflowName);
    Optional<WorkflowDefinition> findFirstByWorkflowNameOrderByVersionDesc(String workflowName);
}
