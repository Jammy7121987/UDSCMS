package ke.university.udscms.reporting.service;

import ke.university.udscms.clearance.repository.ClearanceRequestRepository;
import ke.university.udscms.finance.repository.FinanceBalanceRepository;
import ke.university.udscms.registrar.repository.CertificateRepository;
import ke.university.udscms.reporting.dto.DashboardResponse;
import ke.university.udscms.reporting.dto.DepartmentPerformanceResponse;
import ke.university.udscms.student.repository.StudentRepository;
import ke.university.udscms.workflow.repository.WorkflowTaskRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Reporting Module â€” Module I (UDSCMS-003 FR-055..FR-060, UDSCMS-004
 * UC-020 Generate Reports). Read-only aggregate queries backing the
 * operational and management dashboards (SCR-002, SCR-005, SCR-007,
 * SCR-009, SCR-012, SCR-019).
 */
@Service
public class ReportingService {

    private final StudentRepository studentRepository;
    private final ClearanceRequestRepository clearanceRequestRepository;
    private final WorkflowTaskRepository workflowTaskRepository;
    private final CertificateRepository certificateRepository;
    private final FinanceBalanceRepository financeBalanceRepository;

    public ReportingService(StudentRepository studentRepository,
                             ClearanceRequestRepository clearanceRequestRepository,
                             WorkflowTaskRepository workflowTaskRepository,
                             CertificateRepository certificateRepository,
                             FinanceBalanceRepository financeBalanceRepository) {
        this.studentRepository = studentRepository;
        this.clearanceRequestRepository = clearanceRequestRepository;
        this.workflowTaskRepository = workflowTaskRepository;
        this.certificateRepository = certificateRepository;
        this.financeBalanceRepository = financeBalanceRepository;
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
}
