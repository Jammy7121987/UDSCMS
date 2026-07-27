package ke.university.udscms.imports.controller;

import ke.university.udscms.imports.dto.ImportSummaryResponse;
import ke.university.udscms.imports.entity.ImportBatch;
import ke.university.udscms.imports.entity.ImportError;
import ke.university.udscms.imports.repository.ImportBatchRepository;
import ke.university.udscms.imports.repository.ImportErrorRepository;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.finance.service.FinanceImportService;
import ke.university.udscms.imports.service.StudentImportService;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * UDSCMS-009 Section 6 â€” Import APIs (IMP-001..IMP-004).
 */
@RestController
@RequestMapping("/imports")
public class ImportController {

    private final StudentImportService studentImportService;
    private final FinanceImportService financeImportService;
    private final ImportBatchRepository importBatchRepository;
    private final ImportErrorRepository importErrorRepository;

    public ImportController(StudentImportService studentImportService,
                             FinanceImportService financeImportService,
                             ImportBatchRepository importBatchRepository,
                             ImportErrorRepository importErrorRepository) {
        this.studentImportService = studentImportService;
        this.financeImportService = financeImportService;
        this.importBatchRepository = importBatchRepository;
        this.importErrorRepository = importErrorRepository;
    }

    @PostMapping(value = "/students", consumes = "multipart/form-data")
    public ResponseEntity<ImportSummaryResponse> importStudents(@RequestParam UUID cohortId,
                                                                 @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(studentImportService.importStudents(cohortId, file));
    }

    @PostMapping(value = "/finance", consumes = "multipart/form-data")
    public ResponseEntity<ImportSummaryResponse> importFinance(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(financeImportService.importBalances(file));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ImportBatch>> history(@RequestParam(required = false) String batchType,
                                                              Pageable pageable) {
        return ResponseEntity.ok(PageResponse.from(
                importBatchRepository.findByBatchTypeOrderByImportedDateDesc(batchType, pageable)));
    }

    @GetMapping("/{batchId}/errors")
    public ResponseEntity<List<ImportError>> errors(@PathVariable UUID batchId) {
        if (!importBatchRepository.existsById(batchId)) {
            throw new EntityNotFoundException("Import Batch", batchId);
        }
        return ResponseEntity.ok(importErrorRepository.findByBatchIdOrderByRowNumberAsc(batchId));
    }
}
