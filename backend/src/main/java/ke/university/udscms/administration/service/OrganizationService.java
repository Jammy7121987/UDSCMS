package ke.university.udscms.administration.service;

import ke.university.udscms.administration.dto.DepartmentRequest;
import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.administration.entity.School;
import ke.university.udscms.administration.repository.DepartmentRepository;
import ke.university.udscms.administration.repository.SchoolRepository;
import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.common.exception.ValidationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * FR-063 (Manage Departments), SCR-015 Department Management.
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

    public List<School> listSchools() {
        return schoolRepository.findAll();
    }

    public List<Department> listDepartments() {
        return departmentRepository.findAll();
    }

    @Transactional
    public Department createDepartment(DepartmentRequest request) {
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
        return department;
    }

    @Transactional
    public Department updateDepartment(UUID departmentId, DepartmentRequest request) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new EntityNotFoundException("Department", departmentId));
        School school = schoolRepository.findById(request.schoolId())
                .orElseThrow(() -> new EntityNotFoundException("School", request.schoolId()));

        department.setDepartmentName(request.departmentName());
        department.setSchool(school);
        departmentRepository.save(department);

        auditService.record("ADMINISTRATION", "DEPARTMENT_UPDATED", "DEPARTMENT", departmentId);
        return department;
    }

    @Transactional
    public void deactivateDepartment(UUID departmentId) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new EntityNotFoundException("Department", departmentId));
        department.setStatus("INACTIVE");
        departmentRepository.save(department);
        auditService.record("ADMINISTRATION", "DEPARTMENT_DEACTIVATED", "DEPARTMENT", departmentId);
    }
}
