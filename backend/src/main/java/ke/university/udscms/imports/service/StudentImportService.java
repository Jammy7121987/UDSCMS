package ke.university.udscms.imports.service;

import ke.university.udscms.administration.entity.Programme;
import ke.university.udscms.administration.repository.ProgrammeRepository;
import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.authentication.entity.UserAccount;
import ke.university.udscms.authentication.repository.RoleRepository;
import ke.university.udscms.authentication.repository.UserAccountRepository;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.common.exception.ImportException;
import ke.university.udscms.imports.dto.ImportSummaryResponse;
import ke.university.udscms.imports.entity.ImportBatch;
import ke.university.udscms.imports.entity.ImportError;
import ke.university.udscms.imports.repository.ImportBatchRepository;
import ke.university.udscms.imports.repository.ImportErrorRepository;
import ke.university.udscms.security.CurrentUser;
import ke.university.udscms.student.entity.GraduationCohort;
import ke.university.udscms.student.entity.Student;
import ke.university.udscms.student.repository.GraduationCohortRepository;
import ke.university.udscms.student.repository.StudentRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.security.SecureRandom;
import java.util.*;

/**
 * Module C support â€” Student Excel Import (UDSCMS-003 FR-010..FR-013,
 * UDSCMS-004 UC-005, UDSCMS-013 Section 18 Excel Import Security).
 * <p>
 * Expected worksheet columns (row 1 header, VR-004):
 * RegistrationNumber | AdmissionNumber | NationalID | FirstName | MiddleName |
 * LastName | Gender | Email | PhoneNumber | ProgrammeCode
 */
@Service
public class StudentImportService {

    private static final List<String> REQUIRED_COLUMNS = List.of(
            "RegistrationNumber", "FirstName", "LastName", "ProgrammeCode");

    private static final List<String> ALL_COLUMNS = List.of(
            "RegistrationNumber", "AdmissionNumber", "NationalID", "FirstName",
            "MiddleName", "LastName", "Gender", "Email", "PhoneNumber", "ProgrammeCode");

    private final GraduationCohortRepository cohortRepository;
    private final StudentRepository studentRepository;
    private final ProgrammeRepository programmeRepository;
    private final ImportBatchRepository importBatchRepository;
    private final ImportErrorRepository importErrorRepository;
    private final AuditService auditService;
    private final UserAccountRepository userAccountRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();

    public StudentImportService(GraduationCohortRepository cohortRepository,
                                 StudentRepository studentRepository,
                                 ProgrammeRepository programmeRepository,
                                 ImportBatchRepository importBatchRepository,
                                 ImportErrorRepository importErrorRepository,
                                 AuditService auditService,
                                 UserAccountRepository userAccountRepository,
                                 RoleRepository roleRepository,
                                 PasswordEncoder passwordEncoder) {
        this.cohortRepository = cohortRepository;
        this.studentRepository = studentRepository;
        this.programmeRepository = programmeRepository;
        this.importBatchRepository = importBatchRepository;
        this.importErrorRepository = importErrorRepository;
        this.auditService = auditService;
        this.userAccountRepository = userAccountRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public ImportSummaryResponse importStudents(UUID cohortId, MultipartFile file) {
        validateFile(file);

        GraduationCohort cohort = cohortRepository.findById(cohortId)
                .orElseThrow(() -> new EntityNotFoundException("Graduation Cohort", cohortId));

        ImportBatch batch = new ImportBatch();
        batch.setBatchType("STUDENT");
        batch.setFileName(file.getOriginalFilename());
        batch.setImportedBy(CurrentUser.getCurrentUserId());

        List<ImportError> errors = new ArrayList<>();
        List<Student> validStudents = new ArrayList<>();
        Set<String> seenInFile = new HashSet<>();

        try (InputStream is = file.getInputStream(); Workbook workbook = new XSSFWorkbook(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(0);
            Map<String, Integer> columnIndex = readHeader(headerRow);

            int totalRows = 0;
            for (int r = 1; r <= sheet.getLastRowNum(); r++) {
                Row row = sheet.getRow(r);
                if (row == null || isRowBlank(row)) {
                    continue;
                }
                totalRows++;

                String regNo = readCell(row, columnIndex.get("RegistrationNumber"));
                String firstName = readCell(row, columnIndex.get("FirstName"));
                String lastName = readCell(row, columnIndex.get("LastName"));
                String programmeCode = readCell(row, columnIndex.get("ProgrammeCode"));

                if (isBlank(regNo) || isBlank(firstName) || isBlank(lastName) || isBlank(programmeCode)) {
                    errors.add(rowError(batch, r + 1, "Missing mandatory field(s) (RegistrationNumber, FirstName, LastName, ProgrammeCode)."));
                    continue;
                }

                if (!seenInFile.add(regNo) || studentRepository.existsByRegistrationNumber(regNo)) {
                    errors.add(rowError(batch, r + 1, "Duplicate registration number: " + regNo));
                    continue;
                }

                Optional<Programme> programme = programmeRepository.findByProgrammeCode(programmeCode);
                if (programme.isEmpty()) {
                    errors.add(rowError(batch, r + 1, "Unknown programme code: " + programmeCode));
                    continue;
                }

                Student student = new Student();
                student.setCohort(cohort);
                student.setProgramme(programme.get());
                student.setRegistrationNumber(regNo);
                student.setAdmissionNumber(readCell(row, columnIndex.get("AdmissionNumber")));
                student.setNationalId(readCell(row, columnIndex.get("NationalID")));
                student.setFirstName(firstName);
                student.setMiddleName(readCell(row, columnIndex.get("MiddleName")));
                student.setLastName(lastName);
                student.setGender(readCell(row, columnIndex.get("Gender")));
                student.setEmail(readCell(row, columnIndex.get("Email")));
                student.setPhoneNumber(readCell(row, columnIndex.get("PhoneNumber")));
                student.setStatus("ACTIVE");

                UserAccount account = provisionStudentAccount(student);
                student.setUserId(account.getUserId());

                validStudents.add(student);
            }

            batch.setTotalRecords(totalRows);
            batch.setSuccessfulRecords(validStudents.size());
            batch.setFailedRecords(errors.size());

        } catch (IOException e) {
            throw new ImportException("Unable to read the uploaded Excel file. Ensure it is a valid .xlsx file.");
        }

        importBatchRepository.save(batch);
        errors.forEach(e -> e.setBatchId(batch.getBatchId()));
        importErrorRepository.saveAll(errors);
        studentRepository.saveAll(validStudents);

        auditService.record("STUDENT_IMPORT", "STUDENTS_IMPORTED", "IMPORT_BATCH", batch.getBatchId());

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
            String value = dataFormatter.formatCellValue(cell).trim();
            index.put(value, cell.getColumnIndex());
        }
        for (String required : REQUIRED_COLUMNS) {
            if (!index.containsKey(required)) {
                throw new ImportException("Excel template is invalid. Missing required column: " + required
                        + ". Expected columns: " + String.join(", ", ALL_COLUMNS));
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

    private final DataFormatter dataFormatter = new DataFormatter();

    private UserAccount provisionStudentAccount(Student student) {
        UserAccount account = new UserAccount();
        account.setUsername(student.getRegistrationNumber());
        account.setFullName(student.getFullName());
        account.setEmail(student.getEmail() != null && !student.getEmail().isBlank()
                ? student.getEmail() : student.getRegistrationNumber().toLowerCase() + "@students.udscms.ac.ke");
        account.setActive(true);
        account.setRoles(new HashSet<>(Set.of(roleRepository.findByRoleName("STUDENT")
                .orElseThrow(() -> new ImportException("STUDENT role is not seeded in the system.")))));

        StringBuilder tempPassword = new StringBuilder(12);
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";
        for (int i = 0; i < 12; i++) {
            tempPassword.append(chars.charAt(random.nextInt(chars.length())));
        }
        account.setPasswordHash(passwordEncoder.encode(tempPassword.toString()));

        userAccountRepository.save(account);
        return account;
    }

    private String readCell(Row row, Integer columnIndex) {
        if (columnIndex == null) {
            return null;
        }
        Cell cell = row.getCell(columnIndex, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        if (cell == null) {
            return null;
        }
        String value = dataFormatter.formatCellValue(cell);
        return value == null ? null : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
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
