package ke.university.udscms.registrar.controller;

import jakarta.validation.Valid;
import ke.university.udscms.authentication.repository.UserAccountRepository;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.registrar.entity.Certificate;
import ke.university.udscms.registrar.service.RegistrarApprovalService;
import ke.university.udscms.security.CurrentUser;
import ke.university.udscms.workflow.dto.TaskDecisionRequest;
import ke.university.udscms.workflow.dto.WorkflowTaskResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * UDSCMS-009 Section 9 â€” Registrar APIs (RGR-001..RGR-004).
 */
@RestController
@RequestMapping("/registrar")
public class RegistrarController {

    private final RegistrarApprovalService registrarApprovalService;
    private final UserAccountRepository userAccountRepository;

    public RegistrarController(RegistrarApprovalService registrarApprovalService,
                                UserAccountRepository userAccountRepository) {
        this.registrarApprovalService = registrarApprovalService;
        this.userAccountRepository = userAccountRepository;
    }

    @GetMapping("/tasks")
    public ResponseEntity<PageResponse<WorkflowTaskResponse>> pendingApprovals(Pageable pageable) {
        return ResponseEntity.ok(registrarApprovalService.pendingApprovals(callerDepartmentId(), pageable));
    }

    @PostMapping("/tasks/{taskId}/approve")
    public ResponseEntity<Certificate> approve(@PathVariable UUID taskId,
                                                @RequestBody(required = false) TaskDecisionRequest request) {
        Certificate certificate = registrarApprovalService.approve(taskId, request != null ? request.remarks() : null);
        return ResponseEntity.ok(certificate);
    }

    @PostMapping("/tasks/{taskId}/reject")
    public ResponseEntity<Void> reject(@PathVariable UUID taskId, @Valid @RequestBody TaskDecisionRequest request) {
        registrarApprovalService.reject(taskId, request.remarks());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/tasks/{taskId}/certificate")
    public ResponseEntity<Certificate> generateCertificate(@PathVariable UUID taskId) {
        return ResponseEntity.ok(registrarApprovalService.generateCertificate(taskId));
    }

    private UUID callerDepartmentId() {
        var user = userAccountRepository.findById(CurrentUser.getCurrentUserId())
                .orElseThrow(() -> new EntityNotFoundException("Current user not found."));
        if (user.getDepartment() == null) {
            throw new EntityNotFoundException("The current user is not assigned to the Registrar department.");
        }
        return user.getDepartment().getDepartmentId();
    }
}
