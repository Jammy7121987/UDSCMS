package ke.university.udscms.reporting.service;

import ke.university.udscms.audit.repository.AuditLogRepository;
import ke.university.udscms.clearance.entity.ClearanceRequest;
import ke.university.udscms.clearance.repository.ClearanceRequestRepository;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.ValidationException;
import ke.university.udscms.finance.repository.FinanceBalanceRepository;
import ke.university.udscms.registrar.repository.CertificateRepository;
import ke.university.udscms.reporting.dto.AuditSummaryResponse;
import ke.university.udscms.reporting.dto.ClearanceReportResponse;
import ke.university.udscms.reporting.dto.DashboardResponse;
import ke.university.udscms.reporting.dto.DepartmentPerformanceResponse;
import ke.university.udscms.student.repository.StudentRepository;
import ke.university.udscms.workflow.repository.WorkflowTaskRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Reporting Module â€” Module I (UDSCMS-003 FR-055..FR-060, UDSCMS-004
 * UC-020 Generate Reports). Read-only aggregate queries backing the
 * operational and management dashboards (SCR-002, SCR-005, SCR-007,
 * SCR-009, SCR-012, SCR-019) and the REST reports API (UDSCMS-009
 * Section 12, REP-001..REP-005).
 */
@Service
public class ReportingService {

    private final StudentRepository studentRepository;
    private final ClearanceRequestRepository clearanceRequestRepository;
    private final WorkflowTaskRepository workflowTaskRepository;
    private final CertificateRepository certificateRepository;
    private final FinanceBalanceRepository financeBalanceRepository;
    private final AuditLogRepository auditLogRepository;

    public ReportingService(StudentRepository studentRepository,
                             ClearanceRequestRepository clearanceRequestRepository,
                             WorkflowTaskRepository workflowTaskRepository,
                             CertificateRepository certificateRepository,
                             FinanceBalanceRepository financeBalanceRepository,
                             AuditLogRepository auditLogRepository) {
        this.studentRepository = studentRepository;
        this.clearanceRequestRepository = clearanceRequestRepository;
        this.workflowTaskRepository = workflowTaskRepository;
        this.certificateRepository = certificateRepository;
        this.financeBalanceRepository = financeBalanceRepository;
        this.auditLogRepository = auditLogRepository;
    }

    /** REP-001 Dashboard. */
    public DashboardResponse dashboard() {
        return new DashboardResponse(
                studentRepository.count(),
                clearanceRequestRepository.countByStatus("ACTIVE"),
                clearanceRequestRepository.countByStatus("COMPLETED"),
                clearanceRequestRepository.countByStatus("REJECTED"),
                workflowTaskRepository.countByStatus("PENDING"),
                certificateRepository.count()
        );
    }

    /**
     * REP-002 Clearance Report. Filterable by status, cohort, and request
     * date range; sortable via the standard Pageable "sort" parameter
     * (e.g. sort=requestDate,desc). Returns a DTO rather than the raw
     * entity because ClearanceRequest.student/cohort are lazy associations
     * and open-in-view is disabled â€” the JOIN FETCH in the repository
     * query loads them within this method's own read transaction.
     */
    @Transactional(readOnly = true)
    public PageResponse<ClearanceReportResponse> searchClearanceReport(
            String status, UUID cohortId, LocalDateTime startDate, LocalDateTime endDate, Pageable pageable) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new ValidationException("startDate must not be after endDate.");
        }
        return PageResponse.from(
                clearanceRequestRepository.search(status, cohortId, startDate, endDate, pageable).map(this::toReportResponse));
    }

    private ClearanceReportResponse toReportResponse(ClearanceRequest cr) {
        return new ClearanceReportResponse(
                cr.getRequestId(),
                cr.getStudent().getRegistrationNumber(),
                cr.getStudent().getFullName(),
                cr.getCohort().getGraduationName(),
                cr.getCurrentState(),
                cr.getProgress(),
                cr.getStatus(),
                cr.getRequestDate(),
                cr.getCompletedDate()
        );
    }

    /** REP-003 Department Performance Report. */
    public List<DepartmentPerformanceResponse> departmentPerformance() {
        List<Object[]> rows = workflowTaskRepository.countGroupedByDepartmentAndStatus();
        Map<UUID, DepartmentPerformanceResponse> byDept = new HashMap<>();

        for (Object[] row : rows) {
            UUID deptId = (UUID) row[0];
            String deptName = (String) row[1];
            String status = (String) row[2];
            long count = ((Number) row[3]).longValue();

            DepartmentPerformanceResponse existing = byDept.get(deptId);
            long approved = existing != null ? existing.approvedCount() : 0;
            long rejected = existing != null ? existing.rejectedCount() : 0;
            long pending = existing != null ? existing.pendingCount() : 0;

            switch (status) {
                case "APPROVED" -> approved += count;
                case "REJECTED" -> rejected += count;
                case "PENDING" -> pending += count;
                default -> { /* ignore other transient statuses */ }
            }

            byDept.put(deptId, new DepartmentPerformanceResponse(deptId, deptName, approved, rejected, pending));
        }

        return List.copyOf(byDept.values());
    }

    /** REP-004 Finance Outstanding Report. */
    public Map<String, Object> financeOutstandingSummary() {
        var balances = financeBalanceRepository.findAll();
        long outstandingCount = balances.stream()
                .filter(b -> b.getOutstandingBalance().signum() > 0)
                .count();
        BigDecimal totalOutstanding = balances.stream()
                .filter(b -> b.getOutstandingBalance().signum() > 0)
                .map(b -> b.getOutstandingBalance())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return Map.of(
                "studentsWithOutstandingBalance", outstandingCount,
                "totalOutstandingBalance", totalOutstanding
        );
    }

    /** REP-005 Audit Report (summary view; full searchable log remains at GET /audit, SCR-020). */
    public AuditSummaryResponse auditSummary() {
        long totalEvents = auditLogRepository.count();
        long eventsLast24Hours = auditLogRepository.countByActionDateAfter(LocalDateTime.now().minusHours(24));

        List<AuditSummaryResponse.ModuleCount> byModule = auditLogRepository.countGroupedByModule().stream()
                .map(row -> new AuditSummaryResponse.ModuleCount((String) row[0], ((Number) row[1]).longValue()))
                .toList();

        return new AuditSummaryResponse(totalEvents, eventsLast24Hours, byModule);
    }
}