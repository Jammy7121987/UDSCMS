package ke.university.udscms.finance.controller;

import jakarta.validation.Valid;
import ke.university.udscms.authentication.repository.UserAccountRepository;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.finance.dto.FinanceTaskResponse;
import ke.university.udscms.finance.service.FinanceApprovalService;
import ke.university.udscms.security.CurrentUser;
import ke.university.udscms.workflow.dto.TaskDecisionRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * UDSCMS-009 Section 8 â€” Finance APIs (FIN-001..FIN-004).
 */
@RestController
@RequestMapping("/finance")
public class FinanceController {

    private final FinanceApprovalService financeApprovalService;
    private final UserAccountRepository userAccountRepository;

    public FinanceController(FinanceApprovalService financeApprovalService, UserAccountRepository userAccountRepository) {
        this.financeApprovalService = financeApprovalService;
        this.userAccountRepository = userAccountRepository;
    }

    @GetMapping("/tasks")
    public ResponseEntity<PageResponse<FinanceTaskResponse>> pendingQueue(Pageable pageable) {
        return ResponseEntity.ok(financeApprovalService.pendingQueue(callerDepartmentId(), pageable));
    }

    @GetMapping("/tasks/{taskId}")
    public ResponseEntity<FinanceTaskResponse> getTask(@PathVariable UUID taskId) {
        return ResponseEntity.ok(financeApprovalService.getTask(taskId));
    }

    @PostMapping("/tasks/{taskId}/approve")
    public ResponseEntity<Void> approve(@PathVariable UUID taskId, @RequestBody(required = false) TaskDecisionRequest request) {
        financeApprovalService.approve(taskId, request != null ? request.remarks() : null);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/tasks/{taskId}/reject")
    public ResponseEntity<Void> reject(@PathVariable UUID taskId, @Valid @RequestBody TaskDecisionRequest request) {
        financeApprovalService.reject(taskId, request.remarks());
        return ResponseEntity.noContent().build();
    }

    private UUID callerDepartmentId() {
        var user = userAccountRepository.findById(CurrentUser.getCurrentUserId())
                .orElseThrow(() -> new EntityNotFoundException("Current user not found."));
        if (user.getDepartment() == null) {
            throw new EntityNotFoundException("The current user is not assigned to the Finance department.");
        }
        return user.getDepartment().getDepartmentId();
    }
}
