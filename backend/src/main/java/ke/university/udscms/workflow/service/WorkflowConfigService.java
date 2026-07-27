package ke.university.udscms.workflow.service;

import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.administration.repository.DepartmentRepository;
import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.common.exception.BusinessRuleException;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.workflow.dto.WorkflowDefinitionRequest;
import ke.university.udscms.workflow.dto.WorkflowStepRequest;
import ke.university.udscms.workflow.entity.WorkflowDefinition;
import ke.university.udscms.workflow.entity.WorkflowStep;
import ke.university.udscms.workflow.repository.WorkflowDefinitionRepository;
import ke.university.udscms.workflow.repository.WorkflowStepRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Workflow Configuration â€” FR-064 Configure Workflow, UC-017 (UDSCMS-004),
 * SCR-016 Workflow Configuration. Definitions are version-controlled
 * (BR-012, UDSCMS-008 Section 18): publishing a version deactivates the
 * previously active version so new requests pick up the new definition
 * while existing instances keep running under their original version.
 */
@Service
public class WorkflowConfigService {

    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowStepRepository workflowStepRepository;
    private final DepartmentRepository departmentRepository;
    private final AuditService auditService;

    public WorkflowConfigService(WorkflowDefinitionRepository workflowDefinitionRepository,
                                  WorkflowStepRepository workflowStepRepository,
                                  DepartmentRepository departmentRepository,
                                  AuditService auditService) {
        this.workflowDefinitionRepository = workflowDefinitionRepository;
        this.workflowStepRepository = workflowStepRepository;
        this.departmentRepository = departmentRepository;
        this.auditService = auditService;
    }

    @Transactional
    public WorkflowDefinition createDraft(WorkflowDefinitionRequest request) {
        int nextVersion = workflowDefinitionRepository
                .findFirstByWorkflowNameOrderByVersionDesc(request.workflowName())
                .map(wd -> wd.getVersion() + 1)
                .orElse(1);

        WorkflowDefinition definition = new WorkflowDefinition();
        definition.setWorkflowName(request.workflowName());
        definition.setVersion(nextVersion);
        definition.setStatus("DRAFT");
        definition.setActive(false);
        workflowDefinitionRepository.save(definition);

        auditService.record("ADMINISTRATION", "WORKFLOW_DRAFT_CREATED", "WORKFLOW_DEFINITION", definition.getWorkflowId());
        return definition;
    }

    @Transactional
    public WorkflowStep addStep(UUID workflowId, WorkflowStepRequest request) {
        WorkflowDefinition workflow = getDefinition(workflowId);
        if (!"DRAFT".equals(workflow.getStatus())) {
            throw new BusinessRuleException("Steps can only be added to a DRAFT workflow version.");
        }

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new EntityNotFoundException("Department", request.departmentId()));

        WorkflowStep step = new WorkflowStep();
        step.setWorkflow(workflow);
        step.setDepartment(department);
        step.setStepName(request.stepName());
        step.setSequenceNo(request.sequenceNo());
        step.setParallelGroup(request.parallelGroup());
        step.setRequired(request.required());
        step.setSlaHours(request.slaHours());
        workflowStepRepository.save(step);

        auditService.record("ADMINISTRATION", "WORKFLOW_STEP_ADDED", "WORKFLOW_STEP", step.getStepId());
        return step;
    }

    @Transactional
    public WorkflowStep updateStep(UUID stepId, WorkflowStepRequest request) {
        WorkflowStep step = workflowStepRepository.findById(stepId)
                .orElseThrow(() -> new EntityNotFoundException("Workflow Step", stepId));
        if (!"DRAFT".equals(step.getWorkflow().getStatus())) {
            throw new BusinessRuleException("Only steps within a DRAFT workflow version can be edited.");
        }

        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new EntityNotFoundException("Department", request.departmentId()));

        step.setDepartment(department);
        step.setStepName(request.stepName());
        step.setSequenceNo(request.sequenceNo());
        step.setParallelGroup(request.parallelGroup());
        step.setRequired(request.required());
        step.setSlaHours(request.slaHours());
        workflowStepRepository.save(step);

        auditService.record("ADMINISTRATION", "WORKFLOW_STEP_UPDATED", "WORKFLOW_STEP", stepId);
        return step;
    }

    @Transactional
    public void deleteStep(UUID stepId) {
        WorkflowStep step = workflowStepRepository.findById(stepId)
                .orElseThrow(() -> new EntityNotFoundException("Workflow Step", stepId));
        if (!"DRAFT".equals(step.getWorkflow().getStatus())) {
            throw new BusinessRuleException("Only steps within a DRAFT workflow version can be deleted.");
        }
        workflowStepRepository.delete(step);
        auditService.record("ADMINISTRATION", "WORKFLOW_STEP_DELETED", "WORKFLOW_STEP", stepId);
    }

    /** Publishing deactivates any previously active version of the same workflow name (BR-012). */
    @Transactional
    public WorkflowDefinition publish(UUID workflowId) {
        WorkflowDefinition workflow = getDefinition(workflowId);
        if (workflow.getSteps().isEmpty()) {
            throw new BusinessRuleException("Cannot publish a workflow with no configured steps.");
        }

        workflowDefinitionRepository.findFirstByWorkflowNameAndActiveTrue(workflow.getWorkflowName())
                .ifPresent(previous -> {
                    previous.setActive(false);
                    previous.setStatus("ARCHIVED");
                    workflowDefinitionRepository.save(previous);
                });

        workflow.setStatus("PUBLISHED");
        workflow.setActive(true);
        workflow.setPublishedDate(LocalDateTime.now());
        workflowDefinitionRepository.save(workflow);

        auditService.record("ADMINISTRATION", "WORKFLOW_PUBLISHED", "WORKFLOW_DEFINITION", workflowId);
        return workflow;
    }

    @Transactional
    public WorkflowDefinition cloneVersion(UUID workflowId) {
        WorkflowDefinition source = getDefinition(workflowId);
        WorkflowDefinition clone = createDraft(new WorkflowDefinitionRequest(source.getWorkflowName()));

        for (WorkflowStep sourceStep : source.getSteps()) {
            WorkflowStep step = new WorkflowStep();
            step.setWorkflow(clone);
            step.setDepartment(sourceStep.getDepartment());
            step.setStepName(sourceStep.getStepName());
            step.setSequenceNo(sourceStep.getSequenceNo());
            step.setParallelGroup(sourceStep.getParallelGroup());
            step.setRequired(sourceStep.getRequired());
            step.setSlaHours(sourceStep.getSlaHours());
            workflowStepRepository.save(step);
        }

        auditService.record("ADMINISTRATION", "WORKFLOW_VERSION_CLONED", "WORKFLOW_DEFINITION", clone.getWorkflowId());
        return clone;
    }

    public List<WorkflowDefinition> list() {
        return workflowDefinitionRepository.findAll();
    }

    public WorkflowDefinition getDefinition(UUID workflowId) {
        return workflowDefinitionRepository.findById(workflowId)
                .orElseThrow(() -> new EntityNotFoundException("Workflow Definition", workflowId));
    }
}
