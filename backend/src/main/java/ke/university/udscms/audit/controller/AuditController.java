package ke.university.udscms.audit.controller;

import ke.university.udscms.audit.entity.AuditLog;
import ke.university.udscms.audit.repository.AuditLogRepository;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.EntityNotFoundException;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * UDSCMS-009 Section 13 â€” Audit APIs (AUD-001/AUD-002), UC-021.
 */
@RestController
public class AuditController {

    private final AuditLogRepository auditLogRepository;

    public AuditController(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping("/audit")
    public ResponseEntity<PageResponse<AuditLog>> search(
            @RequestParam(required = false) UUID userId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            Pageable pageable) {
        return ResponseEntity.ok(PageResponse.from(
                auditLogRepository.search(userId, action, module, startDate, endDate, pageable)));
    }

    @GetMapping("/audit/{auditId}")
    public ResponseEntity<AuditLog> get(@PathVariable UUID auditId) {
        return ResponseEntity.ok(auditLogRepository.findById(auditId)
                .orElseThrow(() -> new EntityNotFoundException("Audit Log", auditId)));
    }
}
