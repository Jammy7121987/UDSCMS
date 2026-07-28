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
 * UDSCMS-009 Section 12 â€” Reports API (REP-001..REP-005), FR-060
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