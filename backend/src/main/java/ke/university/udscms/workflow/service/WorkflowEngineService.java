package ke.university.udscms.workflow.service;

import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.clearance.entity.ClearanceRequest;
import ke.university.udscms.clearance.repository.ClearanceRequestRepository;
import ke.university.udscms.common.exception.BusinessRuleException;
import ke.university.udscms.common.exception.ValidationException;
import ke.university.udscms.common.exception.WorkflowException;
import ke.university.udscms.notification.service.NotificationService;
import ke.university.udscms.workflow.entity.*;
import ke.university.udscms.workflow.repository.ApprovalRepository;
import ke.university.udscms.workflow.repository.WorkflowInstanceRepository;
import ke.university.udscms.workflow.repository.WorkflowStepRepository;
import ke.university.udscms.workflow.repository.WorkflowTaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The Workflow Engine â€” the core module of UDSCMS (UDSCMS-008). Executes
 * configurable, sequential/parallel approval workflows without hard-coded
 * business logic (BR-012, FR-023..FR-032).
 * <p>
 * Internal system use cases implemented here (UDSCMS-004 architect review):
 * SUC-001 Create Workflow Tasks, SUC-002 Evaluate Workflow Transition Rules,
 * SUC-003 Activate Finance Stage (generalized to "activate next stage"),
 * SUC-007 Archive Completed Clearance Request.
 */
@Service
public class WorkflowEngineService {

    private final WorkflowStepRepository workflowStepRepository;
    private final WorkflowInstanceRepository workflowInstanceRepository;
    private final WorkflowTaskRepository workflowTaskRepository;
    private final ApprovalRepository approvalRepository;
    private final ClearanceRequestRepository clearanceRequestRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public WorkflowEngineService(WorkflowStepRepository workflowStepRepository,
                                  WorkflowInstanceRepository workflowInstanceRepository,
                                  WorkflowTaskRepository workflowTaskRepository,
                                  ApprovalRepository approvalRepository,
                                  ClearanceRequestRepository clearanceRequestRepository,
                                  AuditService auditService,
                                  NotificationService notificationService) {
        this.workflowStepRepository = workflowStepRepository;
        this.workflowInstanceRepository = workflowInstanceRepository;
        this.workflowTaskRepository = workflowTaskRepository;
        this.approvalRepository = approvalRepository;
        this.clearanceRequestRepository = clearanceRequestRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    /**
     * TR-001: Student submits -> create workflow instance, generate the
     * first sequence group's tasks (FR-021/FR-022).
     */
    @Transactional
    public WorkflowInstance startWorkflow(ClearanceRequest request) {
        WorkflowInstance instance = new WorkflowInstance();
        instance.setWorkflow(request.getWorkflow());
        instance.setRequestId(request.getRequestId());
        instance.setCurrentState("DEPARTMENT_REVIEW");
        workflowInstanceRepository.save(instance);

        List<WorkflowStep> steps = workflowStepRepository
                .findByWorkflow_WorkflowIdOrderBySequenceNoAsc(request.getWorkflow().getWorkflowId());
        if (steps.isEmpty()) {
            throw new WorkflowException("The workflow definition has no configured steps.");
        }

        int firstSequence = steps.get(0).getSequenceNo();
        generateTasksForSequence(instance, steps, firstSequence);

        auditService.record("WORKFLOW", "WORKFLOW_INSTANCE_STARTED", "WORKFLOW_INSTANCE", instance.getInstanceId());
        return instance;
    }

    /** SUC-001: Create the workflow tasks for every step at the given sequence number (parallel group). */
    private void generateTasksForSequence(WorkflowInstance instance, List<WorkflowStep> allSteps, int sequenceNo) {
        List<WorkflowStep> stepsAtSequence = allSteps.stream()
                .filter(s -> s.getSequenceNo() == sequenceNo)
                .toList();

        for (WorkflowStep step : stepsAtSequence) {
            WorkflowTask task = new WorkflowTask();
            task.setInstance(instance);
            task.setStep(step);
            task.setStatus("PENDING");
            workflowTaskRepository.save(task);
            auditService.record("WORKFLOW", "TASK_CREATED", "WORKFLOW_TASK", task.getTaskId());
        }
        instance.setCurrentStep(stepsAtSequence.get(0).getStepId());
        workflowInstanceRepository.save(instance);
    }

    /**
     * Records an officer's decision against a task and evaluates the
     * transition rules (SUC-002). Callers (Department/Finance/Registrar
     * approval services) perform their own domain-specific pre-checks
     * (e.g. finance balance eligibility) before invoking this method.
     */
    @Transactional
    public Approval recordDecision(UUID taskId, UUID officerId, String decision, String remarks) {
        WorkflowTask task = workflowTaskRepository.findById(taskId)
                .orElseThrow(() -> new WorkflowException("Workflow task not found: " + taskId));

        if (!"PENDING".equals(task.getStatus())) {
            throw new BusinessRuleException("This task has already been actioned.");
        }
        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
            throw new WorkflowException("Decision must be APPROVED or REJECTED.");
        }
        if ("REJECTED".equals(decision) && (remarks == null || remarks.isBlank())) {
            throw new ValidationException("Remarks are mandatory when rejecting (VR-005).");
        }

        task.setAssignedUserId(officerId);
        task.setStatus(decision);
        task.setCompletedDate(LocalDateTime.now());
        task.setRemarks(remarks);
        workflowTaskRepository.save(task);

        Approval approval = new Approval();
        approval.setTaskId(taskId);
        approval.setOfficerId(officerId);
        approval.setDecision(decision);
        approval.setRemarks(remarks);
        approvalRepository.save(approval);

        auditService.record("WORKFLOW", "TASK_" + decision, "WORKFLOW_TASK", taskId);

        evaluateTransition(task.getInstance().getInstanceId());
        return approval;
    }

    /** SUC-002: Evaluate Workflow Transition Rules (TR-002..TR-006). */
    @Transactional
    public void evaluateTransition(UUID instanceId) {
        WorkflowInstance instance = workflowInstanceRepository.findById(instanceId)
                .orElseThrow(() -> new WorkflowException("Workflow instance not found: " + instanceId));

        if ("CLEARED".equals(instance.getCurrentState()) || "REJECTED".equals(instance.getCurrentState())) {
            return; // Already terminal
        }

        List<WorkflowStep> allSteps = workflowStepRepository
                .findByWorkflow_WorkflowIdOrderBySequenceNoAsc(instance.getWorkflow().getWorkflowId());
        List<WorkflowTask> instanceTasks = workflowTaskRepository.findByInstance_InstanceId(instanceId);

        int currentSequence = instanceTasks.stream()
                .filter(t -> "PENDING".equals(t.getStatus()))
                .map(t -> t.getStep().getSequenceNo())
                .min(Comparator.naturalOrder())
                .orElse(-1);

        if (currentSequence == -1) {
            return; // No pending tasks remain at all â€” nothing left to evaluate defensively
        }

        List<WorkflowTask> tasksAtCurrentSequence = instanceTasks.stream()
                .filter(t -> t.getStep().getSequenceNo() == currentSequence)
                .toList();

        boolean anyPending = tasksAtCurrentSequence.stream().anyMatch(t -> "PENDING".equals(t.getStatus()));
        if (anyPending) {
            return; // Wait for the remaining parallel tasks in this group
        }

        boolean requiredRejected = tasksAtCurrentSequence.stream()
                .anyMatch(t -> Boolean.TRUE.equals(t.getStep().getRequired()) && "REJECTED".equals(t.getStatus()));

        if (requiredRejected) {
            rejectInstance(instance);
            return;
        }

        // TR-002/TR-003: Required approvals for this stage complete -> advance
        int maxSequence = allSteps.stream().mapToInt(WorkflowStep::getSequenceNo).max().orElse(currentSequence);
        Optional<Integer> nextSequence = allSteps.stream()
                .map(WorkflowStep::getSequenceNo)
                .filter(s -> s > currentSequence)
                .min(Comparator.naturalOrder());

        if (nextSequence.isPresent()) {
            generateTasksForSequence(instance, allSteps, nextSequence.get());
            updateInstanceState(instance, nextSequence.get(), maxSequence);
        } else {
            completeInstance(instance);
        }
    }

    private void updateInstanceState(WorkflowInstance instance, int nextSequence, int maxSequence) {
        // Convention: the final two sequence numbers represent Finance then Registrar review,
        // consistent with the reference workflow in UDSCMS-008 Section 7.
        if (nextSequence == maxSequence) {
            instance.setCurrentState("REGISTRAR_REVIEW");
        } else if (nextSequence == maxSequence - 1) {
            instance.setCurrentState("FINANCE_REVIEW");
        } else {
            instance.setCurrentState("DEPARTMENT_REVIEW");
        }
        workflowInstanceRepository.save(instance);
        updateRequestProgress(instance);
    }

    /** TR-004/TR-006: Final stage approved -> mark cleared; certificate generation is triggered by the caller. */
    private void completeInstance(WorkflowInstance instance) {
        instance.setCurrentState("CLEARED");
        instance.setCompletedAt(LocalDateTime.now());
        workflowInstanceRepository.save(instance);

        ClearanceRequest request = clearanceRequestRepository.findById(instance.getRequestId())
                .orElseThrow(() -> new WorkflowException("Clearance request not found for instance."));
        request.setCurrentState("CLEARED");
        request.setStatus("COMPLETED");
        request.setProgress(100);
        request.setCompletedDate(LocalDateTime.now());
        clearanceRequestRepository.save(request);

        auditService.record("WORKFLOW", "WORKFLOW_COMPLETED", "WORKFLOW_INSTANCE", instance.getInstanceId());
        notifyStudent(request, "Clearance Approved",
                "Congratulations! Your clearance request has been fully approved.");
    }

    /** TR-005: Any required stage rejected -> reject the whole workflow, notify the student with remarks (BR-008). */
    private void rejectInstance(WorkflowInstance instance) {
        instance.setCurrentState("REJECTED");
        instance.setCompletedAt(LocalDateTime.now());
        workflowInstanceRepository.save(instance);

        ClearanceRequest request = clearanceRequestRepository.findById(instance.getRequestId())
                .orElseThrow(() -> new WorkflowException("Clearance request not found for instance."));
        request.setCurrentState("REJECTED");
        request.setStatus("REJECTED");
        clearanceRequestRepository.save(request);

        auditService.record("WORKFLOW", "WORKFLOW_REJECTED", "WORKFLOW_INSTANCE", instance.getInstanceId());
        notifyStudent(request, "Clearance Rejected",
                "Your clearance request was rejected. Please check your clearance status for department remarks.");
    }

    private void updateRequestProgress(WorkflowInstance instance) {
        ClearanceRequest request = clearanceRequestRepository.findById(instance.getRequestId())
                .orElseThrow(() -> new WorkflowException("Clearance request not found for instance."));
        request.setCurrentState(instance.getCurrentState());
        int progress = switch (instance.getCurrentState()) {
            case "DEPARTMENT_REVIEW" -> 25;
            case "FINANCE_REVIEW" -> 60;
            case "REGISTRAR_REVIEW" -> 85;
            case "CLEARED" -> 100;
            default -> request.getProgress();
        };
        request.setProgress(progress);
        clearanceRequestRepository.save(request);
    }

    private void notifyStudent(ClearanceRequest request, String subject, String message) {
        UUID studentUserId = request.getStudent().getUserId();
        if (studentUserId != null) {
            notificationService.notifyUser(studentUserId, subject, message);
        }
    }
}
