package ke.university.udscms.department.service;

import ke.university.udscms.clearance.entity.ClearanceRequest;
import ke.university.udscms.clearance.repository.ClearanceRequestRepository;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.security.CurrentUser;
import ke.university.udscms.workflow.dto.WorkflowTaskResponse;
import ke.university.udscms.workflow.entity.WorkflowInstance;
import ke.university.udscms.workflow.entity.WorkflowTask;
import ke.university.udscms.workflow.repository.WorkflowTaskRepository;
import ke.university.udscms.workflow.service.WorkflowEngineService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Department Module â€” Module E (UDSCMS-003 FR-033..FR-040, UDSCMS-004
 * UC-010 Approve, UC-011 Reject, UC-012 Bulk Approval).
 */
@Service
public class DepartmentApprovalService {

    private final WorkflowTaskRepository workflowTaskRepository;
    private final ClearanceRequestRepository clearanceRequestRepository;
    private final WorkflowEngineService workflowEngineService;

    public DepartmentApprovalService(WorkflowTaskRepository workflowTaskRepository,
                                      ClearanceRequestRepository clearanceRequestRepository,
                                      WorkflowEngineService workflowEngineService) {
        this.workflowTaskRepository = workflowTaskRepository;
        this.clearanceRequestRepository = clearanceRequestRepository;
        this.workflowEngineService = workflowEngineService;
    }

    /** DEP-001 Pending Tasks, SCR-005 Department Dashboard. */
    public PageResponse<WorkflowTaskResponse> pendingTasksForDepartment(UUID departmentId, Pageable pageable) {
        Page<WorkflowTask> page = workflowTaskRepository.findPendingByDepartment(departmentId, pageable);
        return PageResponse.from(page.map(this::toResponse));
    }

    /** DEP-002 Task Details, SCR-006 Department Review. */
    public WorkflowTaskResponse getTask(UUID taskId) {
        WorkflowTask task = workflowTaskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Workflow Task", taskId));
        return toResponse(task);
    }

    /** DEP-003 Approve. */
    @Transactional
    public void approve(UUID taskId, String remarks) {
        workflowEngineService.recordDecision(taskId, CurrentUser.getCurrentUserId(), "APPROVED", remarks);
    }

    /** DEP-004 Reject (VR-005: remarks mandatory, enforced in the workflow engine). */
    @Transactional
    public void reject(UUID taskId, String remarks) {
        workflowEngineService.recordDecision(taskId, CurrentUser.getCurrentUserId(), "REJECTED", remarks);
    }

    /** DEP-005 Bulk Approval â€” FR-039: bulk approval generates individual approval records. */
    @Transactional
    public List<UUID> bulkApprove(List<UUID> taskIds, String remarks) {
        UUID officerId = CurrentUser.getCurrentUserId();
        for (UUID taskId : taskIds) {
            workflowEngineService.recordDecision(taskId, officerId, "APPROVED", remarks);
        }
        return taskIds;
    }

    /** DEP-006 Bulk Reject. */
    @Transactional
    public List<UUID> bulkReject(List<UUID> taskIds, String remarks) {
        UUID officerId = CurrentUser.getCurrentUserId();
        for (UUID taskId : taskIds) {
            workflowEngineService.recordDecision(taskId, officerId, "REJECTED", remarks);
        }
        return taskIds;
    }

    private WorkflowTaskResponse toResponse(WorkflowTask task) {
        WorkflowInstance instance = task.getInstance();
        ClearanceRequest request = clearanceRequestRepository.findById(instance.getRequestId())
                .orElseThrow(() -> new EntityNotFoundException("Clearance Request", instance.getRequestId()));
        return new WorkflowTaskResponse(
                task.getTaskId(),
                request.getStudent().getRegistrationNumber(),
                request.getStudent().getFullName(),
                request.getStudent().getProgramme().getProgrammeName(),
                task.getStep().getDepartment().getDepartmentName(),
                task.getStatus(),
                task.getAssignedDate(),
                task.getStep().getSlaHours()
        );
    }
}
