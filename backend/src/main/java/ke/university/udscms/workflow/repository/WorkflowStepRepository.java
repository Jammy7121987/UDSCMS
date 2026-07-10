package ke.university.udscms.workflow.repository;

import ke.university.udscms.workflow.entity.WorkflowStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WorkflowStepRepository extends JpaRepository<WorkflowStep, UUID> {
    List<WorkflowStep> findByWorkflow_WorkflowIdOrderBySequenceNoAsc(UUID workflowId);
}
