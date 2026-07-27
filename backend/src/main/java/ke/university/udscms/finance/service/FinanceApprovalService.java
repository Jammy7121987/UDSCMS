package ke.university.udscms.finance.service;

import ke.university.udscms.clearance.entity.ClearanceRequest;
import ke.university.udscms.clearance.repository.ClearanceRequestRepository;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.finance.dto.FinanceTaskResponse;
import ke.university.udscms.finance.repository.FinanceBalanceRepository;
import ke.university.udscms.security.CurrentUser;
import ke.university.udscms.workflow.entity.WorkflowInstance;
import ke.university.udscms.workflow.entity.WorkflowTask;
import ke.university.udscms.workflow.repository.WorkflowTaskRepository;
import ke.university.udscms.workflow.service.WorkflowEngineService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Finance Module â€” Module F (UDSCMS-003 FR-043..FR-046, UDSCMS-004
 * UC-013 Finance Approval, UC-014 Finance Rejection). Finance review only
 * becomes reachable once all mandatory departmental approvals are complete
 * (BR-006), which the Workflow Engine already guarantees by only creating
 * the Finance-stage task after that point.
 */
@Service
public class FinanceApprovalService {

    private final WorkflowTaskRepository workflowTaskRepository;
    private final ClearanceRequestRepository clearanceRequestRepository;
    private final FinanceBalanceRepository financeBalanceRepository;
    private final WorkflowEngineService workflowEngineService;

    public FinanceApprovalService(WorkflowTaskRepository workflowTaskRepository,
                                   ClearanceRequestRepository clearanceRequestRepository,
                                   FinanceBalanceRepository financeBalanceRepository,
                                   WorkflowEngineService workflowEngineService) {
        this.workflowTaskRepository = workflowTaskRepository;
        this.clearanceRequestRepository = clearanceRequestRepository;
        this.financeBalanceRepository = financeBalanceRepository;
        this.workflowEngineService = workflowEngineService;
    }

    /** FIN-001 Pending Queue, SCR-007 Finance Dashboard. */
    public PageResponse<FinanceTaskResponse> pendingQueue(UUID financeDepartmentId, Pageable pageable) {
        Page<WorkflowTask> page = workflowTaskRepository.findPendingByDepartment(financeDepartmentId, pageable);
        return PageResponse.from(page.map(this::toResponse));
    }

    /** FIN-002 Review Student, SCR-008 Finance Review. */
    public FinanceTaskResponse getTask(UUID taskId) {
        WorkflowTask task = workflowTaskRepository.findById(taskId)
                .orElseThrow(() -> new EntityNotFoundException("Workflow Task", taskId));
        return toResponse(task);
    }

    /** FIN-003 Approve. */
    @Transactional
    public void approve(UUID taskId, String remarks) {
        workflowEngineService.recordDecision(taskId, CurrentUser.getCurrentUserId(), "APPROVED", remarks);
    }

    /** FIN-004 Reject â€” typically for an outstanding balance (UC-013 alternative flow). */
    @Transactional
    public void reject(UUID taskId, String remarks) {
        workflowEngineService.recordDecision(taskId, CurrentUser.getCurrentUserId(), "REJECTED", remarks);
    }

    private FinanceTaskResponse toResponse(WorkflowTask task) {
        WorkflowInstance instance = task.getInstance();
        ClearanceRequest request = clearanceRequestRepository.findById(instance.getRequestId())
                .orElseThrow(() -> new EntityNotFoundException("Clearance Request", instance.getRequestId()));

        var financeBalance = financeBalanceRepository.findByStudent_StudentId(request.getStudent().getStudentId());
        BigDecimal balance = financeBalance.map(fb -> fb.getOutstandingBalance()).orElse(BigDecimal.ZERO);
        String currency = financeBalance.map(fb -> fb.getCurrency()).orElse("KES");

        return new FinanceTaskResponse(
                task.getTaskId(),
                request.getStudent().getRegistrationNumber(),
                request.getStudent().getFullName(),
                balance,
                currency,
                task.getStatus(),
                task.getAssignedDate()
        );
    }
}
