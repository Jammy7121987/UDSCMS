package ke.university.udscms.workflow.service;

import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.administration.repository.DepartmentRepository;
import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.common.exception.BusinessRuleException;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.workflow.dto.WorkflowDefinitionRequest;
import ke.university.udscms.workflow.dto.WorkflowDefinitionResponse;
import ke.university.udscms.workflow.dto.WorkflowStepRequest;
import ke.university.udscms.workflow.dto.WorkflowStepResponse;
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
 * Workflow Configuration — FR-064 Configure Workflow, UC-017 (UDSCMS-004),
 * SCR-016 Workflow Configuration. Definitions are version-controlled
 * (BR-012, UDSCMS-008 Section 18): publishing a version deactivates the
 * previously active version so new requests pick up the new definition
 * while existing instances keep running under their original version.
 * <p>
 * All public methods return DTOs rather than raw entities: WorkflowStep.department
 * and WorkflowDefinition.steps are lazy associations, and with
 * open-in-view disabled, returning them directly would throw
 * LazyInitializationException the moment the response body is serialized
 * outside the transactional session. Every read/mutation that returns
 * data is therefore wrapped in a transaction that stays open long enough
 * to fully populate the DTO before returning.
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
    public WorkflowDefinitionResponse createDraft(WorkflowDefinitionRequest request) {
        return toResponse(createDraftEntity(request));
    }

    private WorkflowDefinition createDraftEntity(WorkflowDefinitionRequest request) {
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
    public WorkflowStepResponse addStep(UUID workflowId, WorkflowStepRequest request) {
        WorkflowDefinition workflow = getDefinitionEntity(workflowId);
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
        workflow.getSteps().add(step);

        auditService.record("ADMINISTRATION", "WORKFLOW_STEP_ADDED", "WORKFLOW_STEP", step.getStepId());
        return toStepResponse(step);
    }

    @Transactional
    public WorkflowStepResponse updateStep(UUID stepId, WorkflowStepRequest request) {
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
        return toStepResponse(step);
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
    public WorkflowDefinitionResponse publish(UUID workflowId) {
        WorkflowDefinition workflow = getDefinitionEntity(workflowId);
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
        return toResponse(workflow);
    }

    @Transactional
    public WorkflowDefinitionResponse cloneVersion(UUID workflowId) {
        WorkflowDefinition source = getDefinitionEntity(workflowId);
        WorkflowDefinition clone = createDraftEntity(new WorkflowDefinitionRequest(source.getWorkflowName()));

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
            clone.getSteps().add(step);
        }

        auditService.record("ADMINISTRATION", "WORKFLOW_VERSION_CLONED", "WORKFLOW_DEFINITION", clone.getWorkflowId());
        return toResponse(clone);
    }

    @Transactional(readOnly = true)
    public List<WorkflowDefinitionResponse> list() {
        return workflowDefinitionRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public WorkflowDefinitionResponse getDefinitionResponse(UUID workflowId) {
        return toResponse(getDefinitionEntity(workflowId));
    }

    @Transactional(readOnly = true)
    public List<WorkflowStepResponse> getSteps(UUID workflowId) {
        return getDefinitionEntity(workflowId).getSteps().stream().map(this::toStepResponse).toList();
    }

    private WorkflowDefinition getDefinitionEntity(UUID workflowId) {
        return workflowDefinitionRepository.findById(workflowId)
                .orElseThrow(() -> new EntityNotFoundException("Workflow Definition", workflowId));
    }

    private WorkflowDefinitionResponse toResponse(WorkflowDefinition workflow) {
        List<WorkflowStepResponse> stepResponses = workflow.getSteps().stream().map(this::toStepResponse).toList();
        return new WorkflowDefinitionResponse(
                workflow.getWorkflowId(),
                workflow.getWorkflowName(),
                workflow.getVersion(),
                workflow.getStatus(),
                workflow.getActive(),
                workflow.getPublishedDate(),
                stepResponses
        );
    }

    private WorkflowStepResponse toStepResponse(WorkflowStep step) {
        return new WorkflowStepResponse(
                step.getStepId(),
                step.getDepartment().getDepartmentId(),
                step.getDepartment().getDepartmentName(),
                step.getStepName(),
                step.getSequenceNo(),
                step.getParallelGroup(),
                step.getRequired(),
                step.getSlaHours()
        );
    }
}
