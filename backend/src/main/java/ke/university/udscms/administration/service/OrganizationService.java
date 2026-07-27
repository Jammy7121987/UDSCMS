package ke.university.udscms.administration.service;

import ke.university.udscms.administration.dto.DepartmentRequest;
import ke.university.udscms.administration.dto.DepartmentResponse;
import ke.university.udscms.administration.dto.SchoolRequest;
import ke.university.udscms.administration.dto.SchoolResponse;
import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.administration.entity.School;
import ke.university.udscms.administration.repository.DepartmentRepository;
import ke.university.udscms.administration.repository.SchoolRepository;
import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.BusinessRuleException;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.common.exception.ValidationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * FR-063 (Manage Departments), SCR-015 Department Management, and School
 * Management (a prerequisite reference table for Department/Programme).
 */
@Service
public class OrganizationService {

    private final SchoolRepository schoolRepository;
    private final DepartmentRepository departmentRepository;
    private final AuditService auditService;

    public OrganizationService(SchoolRepository schoolRepository,
                                DepartmentRepository departmentRepository,
                                AuditService auditService) {
        this.schoolRepository = schoolRepository;
        this.departmentRepository = departmentRepository;
        this.auditService = auditService;
    }

    // ---- Schools ----

    public List<School> listSchools() {
        return schoolRepository.findAll();
    }

    public PageResponse<SchoolResponse> searchSchools(String search, Pageable pageable) {
        return PageResponse.from(schoolRepository.search(search, pageable).map(this::toResponse));
    }

    public SchoolResponse getSchool(UUID schoolId) {
        return toResponse(schoolRepository.findById(schoolId)
                .orElseThrow(() -> new EntityNotFoundException("School", schoolId)));
    }

    @Transactional
    public SchoolResponse createSchool(SchoolRequest request) {
        if (schoolRepository.existsBySchoolCode(request.schoolCode())) {
            throw new ValidationException("School code already exists.");
        }
        School school = new School();
        school.setSchoolCode(request.schoolCode());
        school.setSchoolName(request.schoolName());
        school.setStatus("ACTIVE");
        schoolRepository.save(school);

        auditService.record("ADMINISTRATION", "SCHOOL_CREATED", "SCHOOL", school.getSchoolId());
        return toResponse(school);
    }

    @Transactional
    public SchoolResponse updateSchool(UUID schoolId, SchoolRequest request) {
        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new EntityNotFoundException("School", schoolId));
        school.setSchoolName(request.schoolName());
        schoolRepository.save(school);

        auditService.record("ADMINISTRATION", "SCHOOL_UPDATED", "SCHOOL", schoolId);
        return toResponse(school);
    }

    @Transactional
    public void deactivateSchool(UUID schoolId) {
        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new EntityNotFoundException("School", schoolId));
        boolean hasActiveDepartments = departmentRepository.search(null, schoolId, org.springframework.data.domain.Pageable.unpaged())
                .stream().anyMatch(d -> "ACTIVE".equals(d.getStatus()));
        if (hasActiveDepartments) {
            throw new BusinessRuleException("Cannot deactivate a school that still has active departments.");
        }
        school.setStatus("INACTIVE");
        schoolRepository.save(school);
        auditService.record("ADMINISTRATION", "SCHOOL_DEACTIVATED", "SCHOOL", schoolId);
    }

    private SchoolResponse toResponse(School school) {
        return new SchoolResponse(school.getSchoolId(), school.getSchoolCode(), school.getSchoolName(), school.getStatus());
    }

    // ---- Departments ----

    public List<Department> listDepartments() {
        return departmentRepository.findAll();
    }

    @Transactional(readOnly = true)
    public PageResponse<DepartmentResponse> searchDepartments(String search, UUID schoolId, Pageable pageable) {
        return PageResponse.from(departmentRepository.search(search, schoolId, pageable).map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public DepartmentResponse getDepartment(UUID departmentId) {
        return toResponse(departmentRepository.findById(departmentId)
                .orElseThrow(() -> new EntityNotFoundException("Department", departmentId)));
    }

    @Transactional
    public DepartmentResponse createDepartment(DepartmentRequest request) {
        if (departmentRepository.existsByDepartmentCode(request.departmentCode())) {
            throw new ValidationException("Department code already exists.");
        }
        School school = schoolRepository.findById(request.schoolId())
                .orElseThrow(() -> new EntityNotFoundException("School", request.schoolId()));

        Department department = new Department();
        department.setDepartmentCode(request.departmentCode());
        department.setDepartmentName(request.departmentName());
        department.setSchool(school);
        department.setStatus("ACTIVE");
        departmentRepository.save(department);

        auditService.record("ADMINISTRATION", "DEPARTMENT_CREATED", "DEPARTMENT", department.getDepartmentId());
        return toResponse(department);
    }

    @Transactional
    public DepartmentResponse updateDepartment(UUID departmentId, DepartmentRequest request) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new EntityNotFoundException("Department", departmentId));
        School school = schoolRepository.findById(request.schoolId())
                .orElseThrow(() -> new EntityNotFoundException("School", request.schoolId()));

        department.setDepartmentName(request.departmentName());
        department.setSchool(school);
        departmentRepository.save(department);

        auditService.record("ADMINISTRATION", "DEPARTMENT_UPDATED", "DEPARTMENT", departmentId);
        return toResponse(department);
    }

    @Transactional
    public void deactivateDepartment(UUID departmentId) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new EntityNotFoundException("Department", departmentId));
        department.setStatus("INACTIVE");
        departmentRepository.save(department);
        auditService.record("ADMINISTRATION", "DEPARTMENT_DEACTIVATED", "DEPARTMENT", departmentId);
    }

    private DepartmentResponse toResponse(Department department) {
        return new DepartmentResponse(
                department.getDepartmentId(),
                department.getDepartmentCode(),
                department.getDepartmentName(),
                department.getStatus(),
                department.getSchool().getSchoolId(),
                department.getSchool().getSchoolName()
        );
    }
}