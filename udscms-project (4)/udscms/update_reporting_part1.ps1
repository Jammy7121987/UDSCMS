$ErrorActionPreference = "Stop"
$ProjectRoot = "E:\UDSCMS"
if (-not (Test-Path -Path $ProjectRoot)) {
    Write-Host "Project root not found: $ProjectRoot" -ForegroundColor Red
    exit 1
}
Set-Location $ProjectRoot

function Write-ProjectFile {
    param(
        [string]$RelativePath,
        [string]$Content
    )
    $FullPath = Join-Path $ProjectRoot $RelativePath
    $Dir = Split-Path -Path $FullPath -Parent
    if (-not (Test-Path -Path $Dir)) {
        New-Item -ItemType Directory -Path $Dir -Force | Out-Null
    }
    $Utf8NoBom = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($FullPath, $Content, $Utf8NoBom)
    Write-Host "Wrote: $RelativePath" -ForegroundColor Cyan
}

$F_backend_src_main_java_ke_university_udscms_reporting_dto_ClearanceReportResponse_java = @'
package ke.university.udscms.reporting.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ClearanceReportResponse(
        UUID requestId,
        String registrationNumber,
        String studentName,
        String cohortName,
        String currentState,
        Integer progress,
        String status,
        LocalDateTime requestDate,
        LocalDateTime completedDate
) {
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\reporting\dto\ClearanceReportResponse.java" -Content $F_backend_src_main_java_ke_university_udscms_reporting_dto_ClearanceReportResponse_java

$F_backend_src_main_java_ke_university_udscms_reporting_dto_AuditSummaryResponse_java = @'
package ke.university.udscms.reporting.dto;

import java.util.List;

public record AuditSummaryResponse(
        long totalEvents,
        long eventsLast24Hours,
        List<ModuleCount> eventsByModule
) {
    public record ModuleCount(String module, long count) {
    }
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\reporting\dto\AuditSummaryResponse.java" -Content $F_backend_src_main_java_ke_university_udscms_reporting_dto_AuditSummaryResponse_java

$F_backend_src_main_java_ke_university_udscms_reporting_service_ReportingService_java = @'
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
 * Reporting Module — Module I (UDSCMS-003 FR-055..FR-060, UDSCMS-004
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
     * and open-in-view is disabled — the JOIN FETCH in the repository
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
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\reporting\service\ReportingService.java" -Content $F_backend_src_main_java_ke_university_udscms_reporting_service_ReportingService_java

$F_backend_src_main_java_ke_university_udscms_reporting_controller_ReportController_java = @'
package ke.university.udscms.reporting.controller;

import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.reporting.dto.AuditSummaryResponse;
import ke.university.udscms.reporting.dto.ClearanceReportResponse;
import ke.university.udscms.reporting.dto.DashboardResponse;
import ke.university.udscms.reporting.dto.DepartmentPerformanceResponse;
import ke.university.udscms.reporting.service.ReportingService;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * UDSCMS-009 Section 12 — Reports API (REP-001..REP-005), FR-060
 * "Export reports to Excel and PDF" (Excel implemented here; PDF export
 * follows the same certificate-rendering approach used in the Registrar
 * module and can be added per report as needed).
 */
@RestController
@RequestMapping("/reports")
public class ReportController {

    private final ReportingService reportingService;

    public ReportController(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> dashboard() {
        return ResponseEntity.ok(reportingService.dashboard());
    }

    /**
     * REP-002 Clearance Report. Supports filtering by status and cohort,
     * a request-date range, and standard Spring pagination/sorting
     * (page, size, sort=field,asc|desc).
     */
    @GetMapping("/clearance")
    public ResponseEntity<PageResponse<ClearanceReportResponse>> clearanceReport(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) UUID cohortId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            Pageable pageable) {
        return ResponseEntity.ok(reportingService.searchClearanceReport(status, cohortId, startDate, endDate, pageable));
    }

    @GetMapping("/departments")
    public ResponseEntity<List<DepartmentPerformanceResponse>> departmentPerformance() {
        return ResponseEntity.ok(reportingService.departmentPerformance());
    }

    @GetMapping("/finance")
    public ResponseEntity<Map<String, Object>> financeReport() {
        return ResponseEntity.ok(reportingService.financeOutstandingSummary());
    }

    /** REP-005 Audit Report. */
    @GetMapping("/audit")
    public ResponseEntity<AuditSummaryResponse> auditReport() {
        return ResponseEntity.ok(reportingService.auditSummary());
    }

    @GetMapping(value = "/departments/export", produces = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
    public ResponseEntity<byte[]> exportDepartmentPerformance() throws IOException {
        List<DepartmentPerformanceResponse> data = reportingService.departmentPerformance();

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Department Performance");
            Row header = sheet.createRow(0);
            String[] columns = {"Department", "Approved", "Rejected", "Pending"};
            for (int i = 0; i < columns.length; i++) {
                header.createCell(i).setCellValue(columns[i]);
            }

            int rowIdx = 1;
            for (DepartmentPerformanceResponse row : data) {
                Row r = sheet.createRow(rowIdx++);
                r.createCell(0).setCellValue(row.departmentName());
                r.createCell(1).setCellValue(row.approvedCount());
                r.createCell(2).setCellValue(row.rejectedCount());
                r.createCell(3).setCellValue(row.pendingCount());
            }
            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"department-performance.xlsx\"")
                    .body(out.toByteArray());
        }
    }
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\reporting\controller\ReportController.java" -Content $F_backend_src_main_java_ke_university_udscms_reporting_controller_ReportController_java

$F_backend_src_main_java_ke_university_udscms_clearance_repository_ClearanceRequestRepository_java = @'
package ke.university.udscms.clearance.repository;

import ke.university.udscms.clearance.entity.ClearanceRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

public interface ClearanceRequestRepository extends JpaRepository<ClearanceRequest, UUID> {

    Optional<ClearanceRequest> findByStudent_StudentIdAndCohort_CohortIdAndStatus(
            UUID studentId, UUID cohortId, String status);

    boolean existsByStudent_StudentIdAndCohort_CohortIdAndStatus(UUID studentId, UUID cohortId, String status);

    @Query("SELECT cr FROM ClearanceRequest cr WHERE cr.student.studentId = :studentId ORDER BY cr.requestDate DESC")
    Page<ClearanceRequest> findByStudent(@Param("studentId") UUID studentId, Pageable pageable);

    Page<ClearanceRequest> findByCurrentStateOrderByRequestDateAsc(String currentState, Pageable pageable);

    long countByStatus(String status);

    @Query(value = "SELECT cr FROM ClearanceRequest cr JOIN FETCH cr.student s JOIN FETCH cr.cohort c WHERE " +
           "(:status IS NULL OR cr.status = :status) AND " +
           "(:cohortId IS NULL OR c.cohortId = :cohortId) AND " +
           "(:startDate IS NULL OR cr.requestDate >= :startDate) AND " +
           "(:endDate IS NULL OR cr.requestDate <= :endDate)",
           countQuery = "SELECT COUNT(cr) FROM ClearanceRequest cr WHERE " +
           "(:status IS NULL OR cr.status = :status) AND " +
           "(:cohortId IS NULL OR cr.cohort.cohortId = :cohortId) AND " +
           "(:startDate IS NULL OR cr.requestDate >= :startDate) AND " +
           "(:endDate IS NULL OR cr.requestDate <= :endDate)")
    Page<ClearanceRequest> search(@Param("status") String status,
                                   @Param("cohortId") UUID cohortId,
                                   @Param("startDate") LocalDateTime startDate,
                                   @Param("endDate") LocalDateTime endDate,
                                   Pageable pageable);
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\clearance\repository\ClearanceRequestRepository.java" -Content $F_backend_src_main_java_ke_university_udscms_clearance_repository_ClearanceRequestRepository_java

$F_backend_src_main_java_ke_university_udscms_audit_repository_AuditLogRepository_java = @'
package ke.university.udscms.audit.repository;

import ke.university.udscms.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    @Query("SELECT a FROM AuditLog a WHERE " +
           "(:userId IS NULL OR a.userId = :userId) AND " +
           "(:action IS NULL OR a.action = :action) AND " +
           "(:module IS NULL OR a.module = :module) AND " +
           "(:startDate IS NULL OR a.actionDate >= :startDate) AND " +
           "(:endDate IS NULL OR a.actionDate <= :endDate) " +
           "ORDER BY a.actionDate DESC")
    Page<AuditLog> search(@Param("userId") UUID userId,
                           @Param("action") String action,
                           @Param("module") String module,
                           @Param("startDate") LocalDateTime startDate,
                           @Param("endDate") LocalDateTime endDate,
                           Pageable pageable);

    @Query("SELECT a.module, COUNT(a) FROM AuditLog a GROUP BY a.module")
    List<Object[]> countGroupedByModule();

    long countByActionDateAfter(LocalDateTime since);
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\audit\repository\AuditLogRepository.java" -Content $F_backend_src_main_java_ke_university_udscms_audit_repository_AuditLogRepository_java

$F_frontend_src_types_reporting_ts = @'
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface DashboardStats {
  totalStudents: number;
  activeClearanceRequests: number;
  clearedRequests: number;
  rejectedRequests: number;
  pendingWorkflowTasks: number;
  certificatesIssued: number;
}

export interface ClearanceReportItem {
  requestId: string;
  registrationNumber: string;
  studentName: string;
  cohortName: string;
  currentState: string;
  progress: number;
  status: string;
  requestDate: string;
  completedDate: string | null;
}

export interface DepartmentPerformance {
  departmentId: string;
  departmentName: string;
  approvedCount: number;
  rejectedCount: number;
  pendingCount: number;
}

export interface FinanceSummary {
  studentsWithOutstandingBalance: number;
  totalOutstandingBalance: number;
}

export interface AuditModuleCount {
  module: string;
  count: number;
}

export interface AuditSummary {
  totalEvents: number;
  eventsLast24Hours: number;
  eventsByModule: AuditModuleCount[];
}

export interface ClearanceReportFilters {
  status?: string;
  cohortId?: string;
  startDate?: string;
  endDate?: string;
  page?: number;
  size?: number;
  sort?: string;
}
'@
Write-ProjectFile -RelativePath "frontend\src\types\reporting.ts" -Content $F_frontend_src_types_reporting_ts

$F_frontend_src_services_reportService_ts = @'
import { apiClient } from '@/services/apiClient';
import {
  AuditSummary, ClearanceReportFilters, ClearanceReportItem, DashboardStats,
  DepartmentPerformance, FinanceSummary, PageResponse,
} from '@/types/reporting';

export function getDashboard() {
  return apiClient.get<DashboardStats>('/reports/dashboard').then((res) => res.data);
}

export function searchClearanceReport(filters: ClearanceReportFilters) {
  return apiClient
    .get<PageResponse<ClearanceReportItem>>('/reports/clearance', { params: filters })
    .then((res) => res.data);
}

export function getDepartmentPerformance() {
  return apiClient.get<DepartmentPerformance[]>('/reports/departments').then((res) => res.data);
}

export function getFinanceSummary() {
  return apiClient.get<FinanceSummary>('/reports/finance').then((res) => res.data);
}

export function getAuditSummary() {
  return apiClient.get<AuditSummary>('/reports/audit').then((res) => res.data);
}

export function exportDepartmentPerformance() {
  return apiClient
    .get('/reports/departments/export', { responseType: 'blob' })
    .then((res) => {
      const url = window.URL.createObjectURL(new Blob([res.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', 'department-performance.xlsx');
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
    });
}

export const reportService = {
  getDashboard, searchClearanceReport, getDepartmentPerformance, getFinanceSummary, getAuditSummary, exportDepartmentPerformance,
};
export default reportService;
'@
Write-ProjectFile -RelativePath "frontend\src\services\reportService.ts" -Content $F_frontend_src_services_reportService_ts

$F_frontend_src_pages_ReportsPage_tsx = @'
import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Tabs, Tab, Grid, Card, CardContent, CircularProgress,
  Table, TableHead, TableRow, TableCell, TableBody, TextField, MenuItem, Stack,
  Button, Alert, TablePagination, Chip, TableSortLabel,
} from '@mui/material';
import DownloadIcon from '@mui/icons-material/Download';
import { reportService } from '@/services/reportService';
import { apiClient } from '@/services/apiClient';
import {
  AuditSummary, ClearanceReportItem, DashboardStats, DepartmentPerformance, FinanceSummary,
} from '@/types/reporting';

interface GraduationCohortOption {
  cohortId: string;
  graduationName: string;
  academicYear: string;
}

function StatCard({ label, value }: { label: string; value: number | string }) {
  return (
    <Card>
      <CardContent>
        <Typography variant="body2" color="text.secondary">{label}</Typography>
        <Typography variant="h4" fontWeight={600}>{value}</Typography>
      </CardContent>
    </Card>
  );
}

function TabPanel({ value, index, children }: { value: number; index: number; children: React.ReactNode }) {
  if (value !== index) return null;
  return <Box sx={{ pt: 2 }}>{children}</Box>;
}

export default function ReportsPage() {
  const [tab, setTab] = useState(0);

  // Overview
  const [dashboard, setDashboard] = useState<DashboardStats | null>(null);
  const [dashboardLoading, setDashboardLoading] = useState(true);

  // Clearance report
  const [cohorts, setCohorts] = useState<GraduationCohortOption[]>([]);
  const [status, setStatus] = useState('');
  const [cohortId, setCohortId] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [sortField, setSortField] = useState('requestDate');
  const [sortDir, setSortDir] = useState<'asc' | 'desc'>('desc');
  const [clearanceRows, setClearanceRows] = useState<ClearanceReportItem[]>([]);
  const [clearanceTotal, setClearanceTotal] = useState(0);
  const [clearancePage, setClearancePage] = useState(0);
  const [clearanceRowsPerPage, setClearanceRowsPerPage] = useState(10);
  const [clearanceLoading, setClearanceLoading] = useState(true);
  const [clearanceError, setClearanceError] = useState<string | null>(null);

  // Department performance
  const [departments, setDepartments] = useState<DepartmentPerformance[]>([]);
  const [departmentsLoading, setDepartmentsLoading] = useState(true);

  // Finance
  const [finance, setFinance] = useState<FinanceSummary | null>(null);
  const [financeLoading, setFinanceLoading] = useState(true);

  // Audit
  const [audit, setAudit] = useState<AuditSummary | null>(null);
  const [auditLoading, setAuditLoading] = useState(true);

  useEffect(() => {
    reportService.getDashboard().then(setDashboard).finally(() => setDashboardLoading(false));
    reportService.getDepartmentPerformance().then(setDepartments).finally(() => setDepartmentsLoading(false));
    reportService.getFinanceSummary().then(setFinance).finally(() => setFinanceLoading(false));
    reportService.getAuditSummary().then(setAudit).finally(() => setAuditLoading(false));

    // Cohort filter is a convenience lookup from the Graduation module; if the
    // current role isn't authorized for it (e.g. Finance Officer, Auditor),
    // fail quietly and simply omit the cohort dropdown rather than break the page.
    apiClient.get<GraduationCohortOption[]>('/graduation-cohorts')
      .then((res) => setCohorts(res.data))
      .catch(() => setCohorts([]));
  }, []);

  const loadClearanceReport = useCallback(() => {
    setClearanceLoading(true);
    setClearanceError(null);
    reportService
      .searchClearanceReport({
        status: status || undefined,
        cohortId: cohortId || undefined,
        startDate: startDate ? `${startDate}T00:00:00` : undefined,
        endDate: endDate ? `${endDate}T23:59:59` : undefined,
        page: clearancePage,
        size: clearanceRowsPerPage,
        sort: `${sortField},${sortDir}`,
      })
      .then((res) => {
        setClearanceRows(res.content);
        setClearanceTotal(res.totalElements);
      })
      .catch((err) => setClearanceError(err?.response?.data?.message ?? 'Unable to load the clearance report.'))
      .finally(() => setClearanceLoading(false));
  }, [status, cohortId, startDate, endDate, clearancePage, clearanceRowsPerPage, sortField, sortDir]);

  useEffect(() => { loadClearanceReport(); }, [loadClearanceReport]);

  const toggleSort = (field: string) => {
    if (sortField === field) {
      setSortDir((prev) => (prev === 'asc' ? 'desc' : 'asc'));
    } else {
      setSortField(field);
      setSortDir('asc');
    }
  };

  const statusColor = (s: string): 'success' | 'error' | 'warning' | 'default' => {
    if (s === 'COMPLETED') return 'success';
    if (s === 'REJECTED') return 'error';
    if (s === 'ACTIVE') return 'warning';
    return 'default';
  };

  return (
    <Box>
      <Typography variant="h5" fontWeight={600} gutterBottom>
        Reports
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
        SCR-019 — operational and management reporting (REP-001..REP-005)
      </Typography>

      <Paper sx={{ mb: 2 }}>
        <Tabs value={tab} onChange={(_e, v) => setTab(v)} variant="scrollable" scrollButtons="auto">
          <Tab label="Overview" />
          <Tab label="Clearance Report" />
          <Tab label="Department Performance" />
          <Tab label="Finance Summary" />
          <Tab label="Audit Summary" />
        </Tabs>
      </Paper>

      <TabPanel value={tab} index={0}>
        {dashboardLoading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <Grid container spacing={2}>
            <Grid item xs={12} sm={6} md={4}><StatCard label="Total Students" value={dashboard?.totalStudents ?? 0} /></Grid>
            <Grid item xs={12} sm={6} md={4}><StatCard label="Active Requests" value={dashboard?.activeClearanceRequests ?? 0} /></Grid>
            <Grid item xs={12} sm={6} md={4}><StatCard label="Cleared" value={dashboard?.clearedRequests ?? 0} /></Grid>
            <Grid item xs={12} sm={6} md={4}><StatCard label="Rejected" value={dashboard?.rejectedRequests ?? 0} /></Grid>
            <Grid item xs={12} sm={6} md={4}><StatCard label="Pending Tasks" value={dashboard?.pendingWorkflowTasks ?? 0} /></Grid>
            <Grid item xs={12} sm={6} md={4}><StatCard label="Certificates Issued" value={dashboard?.certificatesIssued ?? 0} /></Grid>
          </Grid>
        )}
      </TabPanel>

      <TabPanel value={tab} index={1}>
        <Stack direction="row" spacing={2} sx={{ mb: 2 }} flexWrap="wrap" useFlexGap>
          <TextField select label="Status" value={status} onChange={(e) => { setStatus(e.target.value); setClearancePage(0); }} size="small" sx={{ width: 180 }}>
            <MenuItem value="">All</MenuItem>
            <MenuItem value="ACTIVE">Active</MenuItem>
            <MenuItem value="COMPLETED">Completed</MenuItem>
            <MenuItem value="REJECTED">Rejected</MenuItem>
          </TextField>
          {cohorts.length > 0 && (
            <TextField select label="Cohort" value={cohortId} onChange={(e) => { setCohortId(e.target.value); setClearancePage(0); }} size="small" sx={{ width: 220 }}>
              <MenuItem value="">All Cohorts</MenuItem>
              {cohorts.map((c) => (
                <MenuItem key={c.cohortId} value={c.cohortId}>{c.graduationName} ({c.academicYear})</MenuItem>
              ))}
            </TextField>
          )}
          <TextField
            label="From"
            type="date"
            value={startDate}
            onChange={(e) => { setStartDate(e.target.value); setClearancePage(0); }}
            size="small"
            InputLabelProps={{ shrink: true }}
          />
          <TextField
            label="To"
            type="date"
            value={endDate}
            onChange={(e) => { setEndDate(e.target.value); setClearancePage(0); }}
            size="small"
            InputLabelProps={{ shrink: true }}
          />
        </Stack>

        {clearanceError && <Alert severity="error" sx={{ mb: 2 }}>{clearanceError}</Alert>}

        <Paper>
          {clearanceLoading ? (
            <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
          ) : (
            <>
              <Table>
                <TableHead>
                  <TableRow>
                    <TableCell>
                      <TableSortLabel active={sortField === 'student.registrationNumber'} direction={sortDir} onClick={() => toggleSort('student.registrationNumber')}>
                        Student
                      </TableSortLabel>
                    </TableCell>
                    <TableCell>Cohort</TableCell>
                    <TableCell>
                      <TableSortLabel active={sortField === 'currentState'} direction={sortDir} onClick={() => toggleSort('currentState')}>
                        State
                      </TableSortLabel>
                    </TableCell>
                    <TableCell>Progress</TableCell>
                    <TableCell>Status</TableCell>
                    <TableCell>
                      <TableSortLabel active={sortField === 'requestDate'} direction={sortDir} onClick={() => toggleSort('requestDate')}>
                        Requested
                      </TableSortLabel>
                    </TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {clearanceRows.length === 0 && (
                    <TableRow><TableCell colSpan={6} align="center">No clearance requests match these filters.</TableCell></TableRow>
                  )}
                  {clearanceRows.map((row) => (
                    <TableRow key={row.requestId} hover>
                      <TableCell>
                        <Typography variant="body2">{row.studentName}</Typography>
                        <Typography variant="caption" color="text.secondary">{row.registrationNumber}</Typography>
                      </TableCell>
                      <TableCell>{row.cohortName}</TableCell>
                      <TableCell>{row.currentState}</TableCell>
                      <TableCell>{row.progress}%</TableCell>
                      <TableCell><Chip size="small" label={row.status} color={statusColor(row.status)} /></TableCell>
                      <TableCell>{new Date(row.requestDate).toLocaleDateString()}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
              <TablePagination
                component="div"
                count={clearanceTotal}
                page={clearancePage}
                onPageChange={(_e, newPage) => setClearancePage(newPage)}
                rowsPerPage={clearanceRowsPerPage}
                onRowsPerPageChange={(e) => { setClearanceRowsPerPage(parseInt(e.target.value, 10)); setClearancePage(0); }}
                rowsPerPageOptions={[5, 10, 25, 50]}
              />
            </>
          )}
        </Paper>
      </TabPanel>

      <TabPanel value={tab} index={2}>
        <Stack direction="row" justifyContent="flex-end" sx={{ mb: 2 }}>
          <Button variant="outlined" startIcon={<DownloadIcon />} onClick={() => reportService.exportDepartmentPerformance()}>
            Export to Excel
          </Button>
        </Stack>
        <Paper>
          {departmentsLoading ? (
            <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
          ) : (
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>Department</TableCell>
                  <TableCell>Approved</TableCell>
                  <TableCell>Rejected</TableCell>
                  <TableCell>Pending</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {departments.length === 0 && (
                  <TableRow><TableCell colSpan={4} align="center">No department activity yet.</TableCell></TableRow>
                )}
                {departments.map((d) => (
                  <TableRow key={d.departmentId} hover>
                    <TableCell>{d.departmentName}</TableCell>
                    <TableCell>{d.approvedCount}</TableCell>
                    <TableCell>{d.rejectedCount}</TableCell>
                    <TableCell>{d.pendingCount}</TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          )}
        </Paper>
      </TabPanel>

      <TabPanel value={tab} index={3}>
        {financeLoading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <Grid container spacing={2}>
            <Grid item xs={12} sm={6}>
              <StatCard label="Students with Outstanding Balance" value={finance?.studentsWithOutstandingBalance ?? 0} />
            </Grid>
            <Grid item xs={12} sm={6}>
              <StatCard
                label="Total Outstanding Balance"
                value={(finance?.totalOutstandingBalance ?? 0).toLocaleString(undefined, { style: 'currency', currency: 'KES' })}
              />
            </Grid>
          </Grid>
        )}
      </TabPanel>

      <TabPanel value={tab} index={4}>
        {auditLoading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <>
            <Grid container spacing={2} sx={{ mb: 2 }}>
              <Grid item xs={12} sm={6}><StatCard label="Total Audit Events" value={audit?.totalEvents ?? 0} /></Grid>
              <Grid item xs={12} sm={6}><StatCard label="Events in Last 24 Hours" value={audit?.eventsLast24Hours ?? 0} /></Grid>
            </Grid>
            <Paper>
              <Table>
                <TableHead>
                  <TableRow>
                    <TableCell>Module</TableCell>
                    <TableCell>Event Count</TableCell>
                  </TableRow>
                </TableHead>
                <TableBody>
                  {(audit?.eventsByModule ?? []).map((m) => (
                    <TableRow key={m.module} hover>
                      <TableCell><Chip size="small" label={m.module} /></TableCell>
                      <TableCell>{m.count}</TableCell>
                    </TableRow>
                  ))}
                </TableBody>
              </Table>
            </Paper>
          </>
        )}
      </TabPanel>
    </Box>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\pages\ReportsPage.tsx" -Content $F_frontend_src_pages_ReportsPage_tsx

$F_frontend_src_app_App_tsx = @'
import { Routes, Route, Navigate } from 'react-router-dom';
import ProtectedRoute from '@/routes/ProtectedRoute';
import AppLayout from '@/app/AppLayout';
import LoginPage from '@/pages/LoginPage';
import DashboardPage from '@/pages/DashboardPage';
import ClearancePage from '@/pages/ClearancePage';
import DepartmentDashboardPage from '@/pages/DepartmentDashboardPage';
import FinanceDashboardPage from '@/pages/FinanceDashboardPage';
import RegistrarDashboardPage from '@/pages/RegistrarDashboardPage';
import StudentImportPage from '@/pages/StudentImportPage';
import FinanceImportPage from '@/pages/FinanceImportPage';
import UserManagementPage from '@/pages/UserManagementPage';
import AuditDashboardPage from '@/pages/AuditDashboardPage';
import UserProfilePage from '@/pages/UserProfilePage';
import NotificationsPage from '@/pages/NotificationsPage';
import AdministrationDashboardPage from '@/pages/AdministrationDashboardPage';
import RoleManagementPage from '@/pages/RoleManagementPage';
import PermissionManagementPage from '@/pages/PermissionManagementPage';
import SchoolManagementPage from '@/pages/SchoolManagementPage';
import DepartmentManagementPage from '@/pages/DepartmentManagementPage';
import ProgrammeManagementPage from '@/pages/ProgrammeManagementPage';
import ReportsPage from '@/pages/ReportsPage';
import PlaceholderPage from '@/pages/PlaceholderPage';

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<AppLayout />}>
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/clearance" element={<ClearancePage />} />

          <Route element={<ProtectedRoute allowedRoles={['DEPARTMENT_OFFICER', 'ADMINISTRATOR']} />}>
            <Route path="/department" element={<DepartmentDashboardPage />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={['FINANCE_OFFICER', 'ADMINISTRATOR']} />}>
            <Route path="/finance" element={<FinanceDashboardPage />} />
            <Route path="/imports/finance" element={<FinanceImportPage />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={['REGISTRAR', 'ADMINISTRATOR']} />}>
            <Route path="/registrar" element={<RegistrarDashboardPage />} />
            <Route path="/imports/students" element={<StudentImportPage />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={['ADMINISTRATOR']} />}>
            <Route path="/administration" element={<AdministrationDashboardPage />} />
            <Route path="/administration/users" element={<UserManagementPage />} />
            <Route path="/administration/roles" element={<RoleManagementPage />} />
            <Route path="/administration/permissions" element={<PermissionManagementPage />} />
            <Route path="/administration/schools" element={<SchoolManagementPage />} />
            <Route path="/administration/departments" element={<DepartmentManagementPage />} />
            <Route path="/administration/programmes" element={<ProgrammeManagementPage />} />
            <Route path="/administration/workflow" element={<PlaceholderPage title="Workflow Configuration" />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={['INTERNAL_AUDITOR', 'ADMINISTRATOR']} />}>
            <Route path="/audit" element={<AuditDashboardPage />} />
          </Route>

          <Route path="/reports" element={<ReportsPage />} />
          <Route path="/notifications" element={<NotificationsPage />} />
          <Route path="/settings" element={<UserProfilePage />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/dashboard" replace />} />
    </Routes>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\app\App.tsx" -Content $F_frontend_src_app_App_tsx

Write-Host "Module Reporting Phase 1 complete."
