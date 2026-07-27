package ke.university.udscms.finance.service;

import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.common.exception.ImportException;
import ke.university.udscms.finance.entity.FinanceBalance;
import ke.university.udscms.finance.repository.FinanceBalanceRepository;
import ke.university.udscms.imports.dto.ImportSummaryResponse;
import ke.university.udscms.imports.entity.ImportBatch;
import ke.university.udscms.imports.entity.ImportError;
import ke.university.udscms.imports.repository.ImportBatchRepository;
import ke.university.udscms.imports.repository.ImportErrorRepository;
import ke.university.udscms.security.CurrentUser;
import ke.university.udscms.student.entity.Student;
import ke.university.udscms.student.repository.StudentRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.*;

/**
 * Module F support â€” Finance Excel Import (UDSCMS-003 FR-041/FR-042,
 * UDSCMS-004 UC-006). Expected columns (row 1 header):
 * RegistrationNumber | OutstandingBalance | Currency (optional, default KES)
 */
@Service
public class FinanceImportService {

    private static final List<String> REQUIRED_COLUMNS = List.of("RegistrationNumber", "OutstandingBalance");

    private final StudentRepository studentRepository;
    private final FinanceBalanceRepository financeBalanceRepository;
    private final ImportBatchRepository importBatchRepository;
    private final ImportErrorRepository importErrorRepository;
    private final AuditService auditService;
    private final DataFormatter dataFormatter = new DataFormatter();

    public FinanceImportService(StudentRepository studentRepository,
                                 FinanceBalanceRepository financeBalanceRepository,
                                 ImportBatchRepository importBatchRepository,
                                 ImportErrorRepository importErrorRepository,
                                 AuditService auditService) {
        this.studentRepository = studentRepository;
        this.financeBalanceRepository = financeBalanceRepository;
        this.importBatchRepository = importBatchRepository;
        this.importErrorRepository = importErrorRepository;
        this.auditService = auditService;
    }

    @Transactional
    public ImportSummaryResponse importBalances(MultipartFile file) {
        validateFile(file);

        ImportBatch batch = new ImportBatch();
        batch.setBatchType("FINANCE");
        batch.setFileName(file.getOriginalFilename());
        batch.setImportedBy(CurrentUser.getCurrentUserId());

        List<ImportError> errors = new ArrayList<>();
        int successCount = 0;
        int totalRows = 0;

        try (InputStream is = file.getInputStream(); Workbook workbook = new XSSFWorkbook(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(0);
            Map<String, Integer> columnIndex = readHeader(headerRow);
            Integer currencyCol = columnIndex.get("Currency");

            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null || isRowBlank(row)) {
                    continue;
                }
                totalRows++;

                String regNo = readCell(row, columnIndex.get("RegistrationNumber"));
                String balanceStr = readCell(row, columnIndex.get("OutstandingBalance"));

                if (regNo == null || regNo.isBlank() || balanceStr == null || balanceStr.isBlank()) {
                    errors.add(rowError(batch, r + 1, "Missing RegistrationNumber or OutstandingBalance."));
                    continue;
                }

                Optional<Student> studentOpt = studentRepository.findByRegistrationNumberAndDeletedFalse(regNo);
                if (studentOpt.isEmpty()) {
                    errors.add(rowError(batch, r + 1, "Student not found for registration number: " + regNo));
                    continue;
                }

                BigDecimal balance;
                try {
                    balance = new BigDecimal(balanceStr.replace(",", "").trim());
                } catch (NumberFormatException e) {
                    errors.add(rowError(batch, r + 1, "OutstandingBalance is not numeric: " + balanceStr));
                    continue;
                }

                Student student = studentOpt.get();
                FinanceBalance financeBalance = financeBalanceRepository
                        .findByStudent_StudentId(student.getStudentId())
                        .orElseGet(() -> {
                            FinanceBalance fb = new FinanceBalance();
                            fb.setStudent(student);
                            return fb;
                        });
                financeBalance.setOutstandingBalance(balance);
                financeBalance.setCurrency(currencyCol != null ? readCell(row, currencyCol) : "KES");
                if (financeBalance.getCurrency() == null || financeBalance.getCurrency().isBlank()) {
                    financeBalance.setCurrency("KES");
                }
                financeBalance.setBatchId(batch.getBatchId());

                financeBalanceRepository.save(financeBalance);
                successCount++;
            }

        } catch (IOException e) {
            throw new ImportException("Unable to read the uploaded Excel file. Ensure it is a valid .xlsx file.");
        }

        batch.setTotalRecords(totalRows);
        batch.setSuccessfulRecords(successCount);
        batch.setFailedRecords(errors.size());
        importBatchRepository.save(batch);
        errors.forEach(e -> e.setBatchId(batch.getBatchId()));
        importErrorRepository.saveAll(errors);

        auditService.record("FINANCE", "FINANCE_BALANCES_IMPORTED", "IMPORT_BATCH", batch.getBatchId());

        List<ImportSummaryResponse.ImportRowError> errorDtos = errors.stream()
                .map(e -> new ImportSummaryResponse.ImportRowError(
                        e.getRowNumber() == null ? 0 : e.getRowNumber(), e.getErrorMessage()))
                .toList();

        return new ImportSummaryResponse(
                batch.getBatchId(), batch.getFileName(), batch.getTotalRecords(),
                batch.getSuccessfulRecords(), batch.getFailedRecords(), batch.getImportedDate(), errorDtos);
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ImportException("No file was uploaded.");
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase().endsWith(".xlsx")) {
            throw new ImportException("Only .xlsx files are supported.");
        }
    }

    private Map<String, Integer> readHeader(Row headerRow) {
        if (headerRow == null) {
            throw new ImportException("The uploaded file has no header row.");
        }
        Map<String, Integer> index = new HashMap<>();
        for (Cell cell : headerRow) {
            index.put(dataFormatter.formatCellValue(cell).trim(), cell.getColumnIndex());
        }
        for (String required : REQUIRED_COLUMNS) {
            if (!index.containsKey(required)) {
                throw new ImportException("Excel template is invalid. Missing required column: " + required);
            }
        }
        return index;
    }

    private ImportError rowError(ImportBatch batch, int rowNumber, String message) {
        ImportError error = new ImportError();
        error.setBatchId(batch.getBatchId());
        error.setRowNumber(rowNumber);
        error.setErrorMessage(message);
        return error;
    }

    private String readCell(Row row, Integer columnIndex) {
        if (columnIndex == null) {
            return null;
        }
        Cell cell = row.getCell(columnIndex, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) {
            return null;
        }
        return dataFormatter.formatCellValue(cell).trim();
    }

    private boolean isRowBlank(Row row) {
        for (Cell cell : row) {
            if (cell.getCellType() != CellType.BLANK) {
                return false;
            }
        }
        return true;
    }
}
