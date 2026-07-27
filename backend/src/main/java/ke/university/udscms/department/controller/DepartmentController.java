package ke.university.udscms.department.controller;

import ke.university.udscms.authentication.repository.UserAccountRepository;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.department.service.DepartmentApprovalService;
import ke.university.udscms.security.CurrentUser;
import ke.university.udscms.workflow.dto.BulkTaskRequest;
import ke.university.udscms.workflow.dto.TaskDecisionRequest;
import ke.university.udscms.workflow.dto.WorkflowTaskResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * UDSCMS-009 Section 7 â€” Department APIs (DEP-001..DEP-006).
 */
@RestController
@RequestMapping("/department")
public class DepartmentController {

    private final DepartmentApprovalService departmentApprovalService;
    private final UserAccountRepository userAccountRepository;

    public DepartmentController(DepartmentApprovalService departmentApprovalService,
                                 UserAccountRepository userAccountRepository) {
        this.departmentApprovalService = departmentApprovalService;
        this.userAccountRepository = userAccountRepository;
    }

    @GetMapping("/tasks")
    public ResponseEntity<PageResponse<WorkflowTaskResponse>> pendingTasks(Pageable pageable) {
        UUID departmentId = callerDepartmentId();
        return ResponseEntity.ok(departmentApprovalService.pendingTasksForDepartment(departmentId, pageable));
    }

    @GetMapping("/tasks/{taskId}")
    public ResponseEntity<WorkflowTaskResponse> getTask(@PathVariable UUID taskId) {
        return ResponseEntity.ok(departmentApprovalService.getTask(taskId));
    }

    @PostMapping("/tasks/{taskId}/approve")
    public ResponseEntity<Void> approve(@PathVariable UUID taskId, @RequestBody(required = false) TaskDecisionRequest request) {
        departmentApprovalService.approve(taskId, request != null ? request.remarks() : null);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/tasks/{taskId}/reject")
    public ResponseEntity<Void> reject(@PathVariable UUID taskId, @Valid @RequestBody TaskDecisionRequest request) {
        departmentApprovalService.reject(taskId, request.remarks());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/tasks/bulk-approve")
    public ResponseEntity<List<UUID>> bulkApprove(@Valid @RequestBody BulkTaskRequest request) {
        return ResponseEntity.ok(departmentApprovalService.bulkApprove(request.taskIds(), request.remarks()));
    }

    @PostMapping("/tasks/bulk-reject")
    public ResponseEntity<List<UUID>> bulkReject(@Valid @RequestBody BulkTaskRequest request) {
        return ResponseEntity.ok(departmentApprovalService.bulkReject(request.taskIds(), request.remarks()));
    }

    private UUID callerDepartmentId() {
        var user = userAccountRepository.findById(CurrentUser.getCurrentUserId())
                .orElseThrow(() -> new EntityNotFoundException("Current user not found."));
        if (user.getDepartment() == null) {
            throw new EntityNotFoundException("The current user is not assigned to a department.");
        }
        return user.getDepartment().getDepartmentId();
    }
}
