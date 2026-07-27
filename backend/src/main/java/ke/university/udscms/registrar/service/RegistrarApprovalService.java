package ke.university.udscms.registrar.service;

import ke.university.udscms.clearance.entity.ClearanceRequest;
import ke.university.udscms.clearance.repository.ClearanceRequestRepository;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.registrar.entity.Certificate;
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

import java.util.UUID;

/**
 * Registrar Module â€” Module G (UDSCMS-003 FR-047..FR-050, UDSCMS-004 UC-015
 * Registrar Final Approval). Approval of the final workflow stage
 * automatically triggers certificate generation (SUC-004, TR-004).
 */
@Service
public class RegistrarApprovalService {

    private final WorkflowTaskRepository workflowTaskRepository;
    private final ClearanceRequestRepository clearanceRequestRepository;
    private final WorkflowEngineService workflowEngineService;
    private final CertificateGenerationService certificateGenerationService;

    public RegistrarApprovalService(WorkflowTaskRepository workflowTaskRepository,
                                     ClearanceRequestRepository clearanceRequestRepository,
                                     WorkflowEngineService workflowEngineService,
                                     CertificateGenerationService certificateGenerationService) {
        this.workflowTaskRepository = workflowTaskRepository;
        this.clearanceRequestRepository = clearanceRequestRepository;
        this.workflowEngineService = workflowEngineService;
        this.certificateGenerationService = certificateGenerationService;
    }

    /** RGR-001 Pending Approvals, SCR-009 Registrar Dashboard. */
    public PageResponse<WorkflowTaskResponse> pendingApprovals(UUID registrarDepartmentId, Pageable pageable) {
        Page<WorkflowTask> page = workflowTaskRepository.findPendingByDepartment(registrarDepartmentId, pageable);
        return PageResponse.from(page.map(this::toResponse));
    }

    /** RGR-002 Final Approval â€” auto-generates the certificate once the workflow reaches CLEARED. */
    @Transactional
    public Certificate approve(UUID taskId, String remarks) {
        WorkflowTask task = workflowTaskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Workflow Task", taskId));
        UUID instanceId = task.getInstance().getInstanceId();

        workflowEngineService.recordDecision(taskId, CurrentUser.getCurrentUserId(), "APPROVED", remarks);

        ClearanceRequest request = clearanceRequestRepository.findById(task.getInstance().getRequestId())
                .orElseThrow(() -> new EntityNotFoundException("Clearance Request", task.getInstance().getRequestId()));

        if ("CLEARED".equals(request.getCurrentState())) {
            return certificateGenerationService.generate(request.getRequestId());
        }
        return null;
    }

    /** RGR-003 Reject. */
    @Transactional
    public void reject(UUID taskId, String remarks) {
        workflowEngineService.recordDecision(taskId, CurrentUser.getCurrentUserId(), "REJECTED", remarks);
    }

    /** RGR-004 Generate Certificate (manual trigger / re-issue path). Accepts a taskId per the API contract. */
    @Transactional
    public Certificate generateCertificate(UUID taskId) {
        WorkflowTask task = workflowTaskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Workflow Task", taskId));
        UUID requestId = task.getInstance().getRequestId();
        return certificateGenerationService.generate(requestId);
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
