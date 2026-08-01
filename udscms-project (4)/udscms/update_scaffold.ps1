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
    Set-Content -Path $FullPath -Value $Content -Encoding UTF8 -NoNewline
    Write-Host "Wrote: $RelativePath" -ForegroundColor Cyan
}

$F_backend_src_main_java_ke_university_udscms_administration_dto_RoleRequest_java = @'
package ke.university.udscms.administration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record RoleRequest(
        @NotBlank(message = "Role name is required") String roleName,
        String description,
        @NotEmpty(message = "At least one permission must be assigned") List<String> permissionNames
) {
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\dto\RoleRequest.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_dto_RoleRequest_java

$F_backend_src_main_java_ke_university_udscms_administration_dto_RoleResponse_java = @'
package ke.university.udscms.administration.dto;

import java.util.List;
import java.util.UUID;

public record RoleResponse(
        UUID id,
        String roleName,
        String description,
        List<String> permissions,
        long assignedUserCount
) {
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\dto\RoleResponse.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_dto_RoleResponse_java

$F_backend_src_main_java_ke_university_udscms_administration_dto_PermissionRequest_java = @'
package ke.university.udscms.administration.dto;

import jakarta.validation.constraints.NotBlank;

public record PermissionRequest(
        @NotBlank(message = "Permission name is required") String permissionName,
        String description
) {
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\dto\PermissionRequest.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_dto_PermissionRequest_java

$F_backend_src_main_java_ke_university_udscms_administration_dto_PermissionResponse_java = @'
package ke.university.udscms.administration.dto;

import java.util.UUID;

public record PermissionResponse(
        UUID id,
        String permissionName,
        String description,
        long assignedRoleCount
) {
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\dto\PermissionResponse.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_dto_PermissionResponse_java

$F_backend_src_main_java_ke_university_udscms_administration_dto_SchoolRequest_java = @'
package ke.university.udscms.administration.dto;

import jakarta.validation.constraints.NotBlank;

public record SchoolRequest(
        @NotBlank(message = "School code is required") String schoolCode,
        @NotBlank(message = "School name is required") String schoolName
) {
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\dto\SchoolRequest.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_dto_SchoolRequest_java

$F_backend_src_main_java_ke_university_udscms_administration_dto_SchoolResponse_java = @'
package ke.university.udscms.administration.dto;

import java.util.UUID;

public record SchoolResponse(
        UUID id,
        String schoolCode,
        String schoolName,
        String status
) {
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\dto\SchoolResponse.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_dto_SchoolResponse_java

$F_backend_src_main_java_ke_university_udscms_administration_dto_DepartmentResponse_java = @'
package ke.university.udscms.administration.dto;

import java.util.UUID;

public record DepartmentResponse(
        UUID id,
        String departmentCode,
        String departmentName,
        String status,
        UUID schoolId,
        String schoolName
) {
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\dto\DepartmentResponse.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_dto_DepartmentResponse_java

$F_backend_src_main_java_ke_university_udscms_administration_dto_ProgrammeResponse_java = @'
package ke.university.udscms.administration.dto;

import java.util.UUID;

public record ProgrammeResponse(
        UUID id,
        String programmeCode,
        String programmeName,
        String level,
        Integer duration,
        String status,
        UUID departmentId,
        String departmentName
) {
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\dto\ProgrammeResponse.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_dto_ProgrammeResponse_java

$F_backend_src_main_java_ke_university_udscms_administration_service_RoleManagementService_java = @'
package ke.university.udscms.administration.service;

import ke.university.udscms.administration.dto.RoleRequest;
import ke.university.udscms.administration.dto.RoleResponse;
import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.authentication.entity.Permission;
import ke.university.udscms.authentication.entity.Role;
import ke.university.udscms.authentication.repository.PermissionRepository;
import ke.university.udscms.authentication.repository.RoleRepository;
import ke.university.udscms.authentication.repository.UserAccountRepository;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.BusinessRuleException;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.common.exception.ValidationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * FR-062 (Manage Roles), UC-019 (UDSCMS-004), SCR-014 Role Management.
 * ROLE/PERMISSION are reference tables without soft-delete columns
 * (UDSCMS-010 Section 6/9); deletion is a hard delete guarded by an
 * in-use check rather than a status flip, consistent with the existing
 * schema (no migration change required).
 */
@Service
public class RoleManagementService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserAccountRepository userAccountRepository;
    private final AuditService auditService;

    public RoleManagementService(RoleRepository roleRepository,
                                  PermissionRepository permissionRepository,
                                  UserAccountRepository userAccountRepository,
                                  AuditService auditService) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userAccountRepository = userAccountRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<RoleResponse> search(String search, Pageable pageable) {
        return PageResponse.from(roleRepository.search(search, pageable).map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> listAll() {
        return roleRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RoleResponse getById(UUID roleId) {
        return toResponse(roleRepository.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundException("Role", roleId)));
    }

    @Transactional
    public RoleResponse create(RoleRequest request) {
        if (roleRepository.existsByRoleName(request.roleName())) {
            throw new ValidationException("Role name already exists.");
        }
        Role role = new Role();
        role.setRoleName(request.roleName());
        role.setDescription(request.description());
        role.setPermissions(resolvePermissions(request.permissionNames()));
        roleRepository.save(role);

        auditService.record("ADMINISTRATION", "ROLE_CREATED", "ROLE", role.getRoleId());
        return toResponse(role);
    }

    @Transactional
    public RoleResponse update(UUID roleId, RoleRequest request) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundException("Role", roleId));

        if (!role.getRoleName().equals(request.roleName()) && roleRepository.existsByRoleName(request.roleName())) {
            throw new ValidationException("Role name already exists.");
        }

        role.setRoleName(request.roleName());
        role.setDescription(request.description());
        role.setPermissions(resolvePermissions(request.permissionNames()));
        roleRepository.save(role);

        auditService.record("ADMINISTRATION", "ROLE_UPDATED", "ROLE", roleId);
        return toResponse(role);
    }

    @Transactional
    public void delete(UUID roleId) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new EntityNotFoundException("Role", roleId));

        long assignedUsers = userAccountRepository.countByRoles_RoleIdAndDeletedFalse(roleId);
        if (assignedUsers > 0) {
            throw new BusinessRuleException(
                    "Cannot delete role \"" + role.getRoleName() + "\": it is still assigned to " + assignedUsers + " user(s).");
        }

        roleRepository.delete(role);
        auditService.record("ADMINISTRATION", "ROLE_DELETED", "ROLE", roleId);
    }

    private Set<Permission> resolvePermissions(List<String> permissionNames) {
        Set<Permission> permissions = new HashSet<>();
        for (String name : permissionNames) {
            Permission permission = permissionRepository.findByPermissionName(name)
                    .orElseThrow(() -> new ValidationException("Unknown permission: " + name));
            permissions.add(permission);
        }
        return permissions;
    }

    private RoleResponse toResponse(Role role) {
        List<String> permissionNames = role.getPermissions().stream()
                .map(Permission::getPermissionName)
                .sorted()
                .collect(Collectors.toList());
        long assignedUserCount = userAccountRepository.countByRoles_RoleIdAndDeletedFalse(role.getRoleId());
        return new RoleResponse(role.getRoleId(), role.getRoleName(), role.getDescription(), permissionNames, assignedUserCount);
    }
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\service\RoleManagementService.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_service_RoleManagementService_java

$F_backend_src_main_java_ke_university_udscms_administration_service_PermissionManagementService_java = @'
package ke.university.udscms.administration.service;

import ke.university.udscms.administration.dto.PermissionRequest;
import ke.university.udscms.administration.dto.PermissionResponse;
import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.authentication.entity.Permission;
import ke.university.udscms.authentication.repository.PermissionRepository;
import ke.university.udscms.authentication.repository.RoleRepository;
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
 * FR-062-adjacent Permission Management, SCR-014. Permissions are the
 * finer-grained authorization units assigned to roles; deletion is a
 * hard delete (no soft-delete columns on PERMISSION, UDSCMS-010 Section 6)
 * guarded by an in-use check against the roles that reference it.
 */
@Service
public class PermissionManagementService {

    private final PermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final AuditService auditService;

    public PermissionManagementService(PermissionRepository permissionRepository,
                                        RoleRepository roleRepository,
                                        AuditService auditService) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public PageResponse<PermissionResponse> search(String search, Pageable pageable) {
        return PageResponse.from(permissionRepository.search(search, pageable).map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> listAll() {
        return permissionRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PermissionResponse getById(UUID permissionId) {
        return toResponse(permissionRepository.findById(permissionId)
                .orElseThrow(() -> new EntityNotFoundException("Permission", permissionId)));
    }

    @Transactional
    public PermissionResponse create(PermissionRequest request) {
        if (permissionRepository.existsByPermissionName(request.permissionName())) {
            throw new ValidationException("Permission name already exists.");
        }
        Permission permission = new Permission();
        permission.setPermissionName(request.permissionName());
        permission.setDescription(request.description());
        permissionRepository.save(permission);

        auditService.record("ADMINISTRATION", "PERMISSION_CREATED", "PERMISSION", permission.getPermissionId());
        return toResponse(permission);
    }

    @Transactional
    public PermissionResponse update(UUID permissionId, PermissionRequest request) {
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new EntityNotFoundException("Permission", permissionId));

        if (!permission.getPermissionName().equals(request.permissionName())
                && permissionRepository.existsByPermissionName(request.permissionName())) {
            throw new ValidationException("Permission name already exists.");
        }

        permission.setPermissionName(request.permissionName());
        permission.setDescription(request.description());
        permissionRepository.save(permission);

        auditService.record("ADMINISTRATION", "PERMISSION_UPDATED", "PERMISSION", permissionId);
        return toResponse(permission);
    }

    @Transactional
    public void delete(UUID permissionId) {
        Permission permission = permissionRepository.findById(permissionId)
                .orElseThrow(() -> new EntityNotFoundException("Permission", permissionId));

        long assignedRoles = roleRepository.countByPermissions_PermissionId(permissionId);
        if (assignedRoles > 0) {
            throw new BusinessRuleException(
                    "Cannot delete permission \"" + permission.getPermissionName() + "\": it is still assigned to "
                            + assignedRoles + " role(s).");
        }

        permissionRepository.delete(permission);
        auditService.record("ADMINISTRATION", "PERMISSION_DELETED", "PERMISSION", permissionId);
    }

    private PermissionResponse toResponse(Permission permission) {
        long assignedRoleCount = roleRepository.countByPermissions_PermissionId(permission.getPermissionId());
        return new PermissionResponse(permission.getPermissionId(), permission.getPermissionName(),
                permission.getDescription(), assignedRoleCount);
    }
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\service\PermissionManagementService.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_service_PermissionManagementService_java

$F_backend_src_main_java_ke_university_udscms_administration_service_OrganizationService_java = @'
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
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\service\OrganizationService.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_service_OrganizationService_java

$F_backend_src_main_java_ke_university_udscms_administration_service_ProgrammeService_java = @'
package ke.university.udscms.administration.service;

import ke.university.udscms.administration.dto.ProgrammeRequest;
import ke.university.udscms.administration.dto.ProgrammeResponse;
import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.administration.entity.Programme;
import ke.university.udscms.administration.repository.DepartmentRepository;
import ke.university.udscms.administration.repository.ProgrammeRepository;
import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.common.exception.ValidationException;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ProgrammeService {

    private final ProgrammeRepository programmeRepository;
    private final DepartmentRepository departmentRepository;
    private final AuditService auditService;

    public ProgrammeService(ProgrammeRepository programmeRepository,
                             DepartmentRepository departmentRepository,
                             AuditService auditService) {
        this.programmeRepository = programmeRepository;
        this.departmentRepository = departmentRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<ProgrammeResponse> list() {
        return programmeRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<ProgrammeResponse> search(String search, UUID departmentId, Pageable pageable) {
        return PageResponse.from(programmeRepository.search(search, departmentId, pageable).map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public ProgrammeResponse getById(UUID programmeId) {
        return toResponse(programmeRepository.findById(programmeId)
                .orElseThrow(() -> new EntityNotFoundException("Programme", programmeId)));
    }

    @Transactional
    public ProgrammeResponse create(ProgrammeRequest request) {
        if (programmeRepository.existsByProgrammeCode(request.programmeCode())) {
            throw new ValidationException("Programme code already exists.");
        }
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new EntityNotFoundException("Department", request.departmentId()));

        Programme programme = new Programme();
        programme.setProgrammeCode(request.programmeCode());
        programme.setProgrammeName(request.programmeName());
        programme.setLevel(request.level());
        programme.setDuration(request.duration());
        programme.setDepartment(department);
        programme.setStatus("ACTIVE");
        programmeRepository.save(programme);

        auditService.record("ADMINISTRATION", "PROGRAMME_CREATED", "PROGRAMME", programme.getProgrammeId());
        return toResponse(programme);
    }

    @Transactional
    public ProgrammeResponse update(UUID programmeId, ProgrammeRequest request) {
        Programme programme = programmeRepository.findById(programmeId)
                .orElseThrow(() -> new EntityNotFoundException("Programme", programmeId));
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new EntityNotFoundException("Department", request.departmentId()));

        programme.setProgrammeName(request.programmeName());
        programme.setLevel(request.level());
        programme.setDuration(request.duration());
        programme.setDepartment(department);
        programmeRepository.save(programme);

        auditService.record("ADMINISTRATION", "PROGRAMME_UPDATED", "PROGRAMME", programmeId);
        return toResponse(programme);
    }

    @Transactional
    public void deactivate(UUID programmeId) {
        Programme programme = programmeRepository.findById(programmeId)
                .orElseThrow(() -> new EntityNotFoundException("Programme", programmeId));
        programme.setStatus("INACTIVE");
        programmeRepository.save(programme);
        auditService.record("ADMINISTRATION", "PROGRAMME_DEACTIVATED", "PROGRAMME", programmeId);
    }

    private ProgrammeResponse toResponse(Programme programme) {
        return new ProgrammeResponse(
                programme.getProgrammeId(),
                programme.getProgrammeCode(),
                programme.getProgrammeName(),
                programme.getLevel(),
                programme.getDuration(),
                programme.getStatus(),
                programme.getDepartment().getDepartmentId(),
                programme.getDepartment().getDepartmentName()
        );
    }
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\service\ProgrammeService.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_service_ProgrammeService_java

$F_backend_src_main_java_ke_university_udscms_administration_controller_OrganizationController_java = @'
package ke.university.udscms.administration.controller;

import jakarta.validation.Valid;
import ke.university.udscms.administration.dto.DepartmentRequest;
import ke.university.udscms.administration.dto.DepartmentResponse;
import ke.university.udscms.administration.dto.SchoolRequest;
import ke.university.udscms.administration.dto.SchoolResponse;
import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.administration.entity.School;
import ke.university.udscms.administration.service.OrganizationService;
import ke.university.udscms.common.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * UDSCMS-009 Section 11 — ADM-007 Departments, plus School Management
 * (a prerequisite reference table for Department/Programme).
 */
@RestController
public class OrganizationController {

    private final OrganizationService organizationService;

    public OrganizationController(OrganizationService organizationService) {
        this.organizationService = organizationService;
    }

    // ---- Schools ----

    @GetMapping("/schools")
    public ResponseEntity<List<School>> listSchools() {
        return ResponseEntity.ok(organizationService.listSchools());
    }

    @GetMapping("/schools/search")
    public ResponseEntity<PageResponse<SchoolResponse>> searchSchools(
            @RequestParam(required = false) String search, Pageable pageable) {
        return ResponseEntity.ok(organizationService.searchSchools(search, pageable));
    }

    @GetMapping("/schools/{id}")
    public ResponseEntity<SchoolResponse> getSchool(@PathVariable UUID id) {
        return ResponseEntity.ok(organizationService.getSchool(id));
    }

    @PostMapping("/schools")
    public ResponseEntity<SchoolResponse> createSchool(@Valid @RequestBody SchoolRequest request) {
        return ResponseEntity.status(201).body(organizationService.createSchool(request));
    }

    @PutMapping("/schools/{id}")
    public ResponseEntity<SchoolResponse> updateSchool(@PathVariable UUID id, @Valid @RequestBody SchoolRequest request) {
        return ResponseEntity.ok(organizationService.updateSchool(id, request));
    }

    @PatchMapping("/schools/{id}/deactivate")
    public ResponseEntity<Void> deactivateSchool(@PathVariable UUID id) {
        organizationService.deactivateSchool(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Departments ----

    @GetMapping("/departments")
    public ResponseEntity<List<Department>> listDepartments() {
        return ResponseEntity.ok(organizationService.listDepartments());
    }

    @GetMapping("/departments/search")
    public ResponseEntity<PageResponse<DepartmentResponse>> searchDepartments(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID schoolId,
            Pageable pageable) {
        return ResponseEntity.ok(organizationService.searchDepartments(search, schoolId, pageable));
    }

    @GetMapping("/departments/{id}")
    public ResponseEntity<DepartmentResponse> getDepartment(@PathVariable UUID id) {
        return ResponseEntity.ok(organizationService.getDepartment(id));
    }

    @PostMapping("/departments")
    public ResponseEntity<DepartmentResponse> createDepartment(@Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.status(201).body(organizationService.createDepartment(request));
    }

    @PutMapping("/departments/{id}")
    public ResponseEntity<DepartmentResponse> updateDepartment(@PathVariable UUID id, @Valid @RequestBody DepartmentRequest request) {
        return ResponseEntity.ok(organizationService.updateDepartment(id, request));
    }

    @PatchMapping("/departments/{id}/deactivate")
    public ResponseEntity<Void> deactivateDepartment(@PathVariable UUID id) {
        organizationService.deactivateDepartment(id);
        return ResponseEntity.noContent().build();
    }
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\controller\OrganizationController.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_controller_OrganizationController_java

$F_backend_src_main_java_ke_university_udscms_administration_controller_ProgrammeController_java = @'
package ke.university.udscms.administration.controller;

import jakarta.validation.Valid;
import ke.university.udscms.administration.dto.ProgrammeRequest;
import ke.university.udscms.administration.dto.ProgrammeResponse;
import ke.university.udscms.administration.service.ProgrammeService;
import ke.university.udscms.common.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Programme management (supports Student Excel Import ProgrammeCode lookups
 * and SCR-015-adjacent administration screens).
 */
@RestController
@RequestMapping("/programmes")
public class ProgrammeController {

    private final ProgrammeService programmeService;

    public ProgrammeController(ProgrammeService programmeService) {
        this.programmeService = programmeService;
    }

    @GetMapping
    public ResponseEntity<List<ProgrammeResponse>> list() {
        return ResponseEntity.ok(programmeService.list());
    }

    @GetMapping("/search")
    public ResponseEntity<PageResponse<ProgrammeResponse>> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID departmentId,
            Pageable pageable) {
        return ResponseEntity.ok(programmeService.search(search, departmentId, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProgrammeResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(programmeService.getById(id));
    }

    @PostMapping
    public ResponseEntity<ProgrammeResponse> create(@Valid @RequestBody ProgrammeRequest request) {
        return ResponseEntity.status(201).body(programmeService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProgrammeResponse> update(@PathVariable UUID id, @Valid @RequestBody ProgrammeRequest request) {
        return ResponseEntity.ok(programmeService.update(id, request));
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        programmeService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\controller\ProgrammeController.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_controller_ProgrammeController_java

$F_backend_src_main_java_ke_university_udscms_administration_controller_RoleController_java = @'
package ke.university.udscms.administration.controller;

import jakarta.validation.Valid;
import ke.university.udscms.administration.dto.PermissionRequest;
import ke.university.udscms.administration.dto.PermissionResponse;
import ke.university.udscms.administration.dto.RoleRequest;
import ke.university.udscms.administration.dto.RoleResponse;
import ke.university.udscms.administration.service.PermissionManagementService;
import ke.university.udscms.administration.service.RoleManagementService;
import ke.university.udscms.common.dto.PageResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * UDSCMS-009 Section 11 — ADM-005 Roles, ADM-006 Permissions.
 * SCR-014 Role Management, Permission Management.
 */
@RestController
public class RoleController {

    private final RoleManagementService roleManagementService;
    private final PermissionManagementService permissionManagementService;

    public RoleController(RoleManagementService roleManagementService,
                           PermissionManagementService permissionManagementService) {
        this.roleManagementService = roleManagementService;
        this.permissionManagementService = permissionManagementService;
    }

    // ---- Roles ----

    @GetMapping("/roles")
    public ResponseEntity<List<RoleResponse>> listRoles() {
        return ResponseEntity.ok(roleManagementService.listAll());
    }

    @GetMapping("/roles/search")
    public ResponseEntity<PageResponse<RoleResponse>> searchRoles(
            @RequestParam(required = false) String search, Pageable pageable) {
        return ResponseEntity.ok(roleManagementService.search(search, pageable));
    }

    @GetMapping("/roles/{id}")
    public ResponseEntity<RoleResponse> getRole(@PathVariable UUID id) {
        return ResponseEntity.ok(roleManagementService.getById(id));
    }

    @PostMapping("/roles")
    public ResponseEntity<RoleResponse> createRole(@Valid @RequestBody RoleRequest request) {
        return ResponseEntity.status(201).body(roleManagementService.create(request));
    }

    @PutMapping("/roles/{id}")
    public ResponseEntity<RoleResponse> updateRole(@PathVariable UUID id, @Valid @RequestBody RoleRequest request) {
        return ResponseEntity.ok(roleManagementService.update(id, request));
    }

    @DeleteMapping("/roles/{id}")
    public ResponseEntity<Void> deleteRole(@PathVariable UUID id) {
        roleManagementService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Permissions ----

    @GetMapping("/permissions")
    public ResponseEntity<List<PermissionResponse>> listPermissions() {
        return ResponseEntity.ok(permissionManagementService.listAll());
    }

    @GetMapping("/permissions/search")
    public ResponseEntity<PageResponse<PermissionResponse>> searchPermissions(
            @RequestParam(required = false) String search, Pageable pageable) {
        return ResponseEntity.ok(permissionManagementService.search(search, pageable));
    }

    @GetMapping("/permissions/{id}")
    public ResponseEntity<PermissionResponse> getPermission(@PathVariable UUID id) {
        return ResponseEntity.ok(permissionManagementService.getById(id));
    }

    @PostMapping("/permissions")
    public ResponseEntity<PermissionResponse> createPermission(@Valid @RequestBody PermissionRequest request) {
        return ResponseEntity.status(201).body(permissionManagementService.create(request));
    }

    @PutMapping("/permissions/{id}")
    public ResponseEntity<PermissionResponse> updatePermission(@PathVariable UUID id, @Valid @RequestBody PermissionRequest request) {
        return ResponseEntity.ok(permissionManagementService.update(id, request));
    }

    @DeleteMapping("/permissions/{id}")
    public ResponseEntity<Void> deletePermission(@PathVariable UUID id) {
        permissionManagementService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\controller\RoleController.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_controller_RoleController_java

$F_backend_src_main_java_ke_university_udscms_administration_repository_SchoolRepository_java = @'
package ke.university.udscms.administration.repository;

import ke.university.udscms.administration.entity.School;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SchoolRepository extends JpaRepository<School, UUID> {
    Optional<School> findBySchoolCode(String schoolCode);
    boolean existsBySchoolCode(String schoolCode);

    @Query("SELECT s FROM School s WHERE s.deleted = false AND (:search IS NULL OR " +
           "LOWER(s.schoolName) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(s.schoolCode) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<School> search(@Param("search") String search, Pageable pageable);
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\repository\SchoolRepository.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_repository_SchoolRepository_java

$F_backend_src_main_java_ke_university_udscms_administration_repository_DepartmentRepository_java = @'
package ke.university.udscms.administration.repository;

import ke.university.udscms.administration.entity.Department;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {
    Optional<Department> findByDepartmentCode(String departmentCode);
    boolean existsByDepartmentCode(String departmentCode);

    @Query("SELECT d FROM Department d WHERE d.deleted = false AND " +
           "(:schoolId IS NULL OR d.school.schoolId = :schoolId) AND (:search IS NULL OR " +
           "LOWER(d.departmentName) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(d.departmentCode) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Department> search(@Param("search") String search, @Param("schoolId") UUID schoolId, Pageable pageable);
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\repository\DepartmentRepository.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_repository_DepartmentRepository_java

$F_backend_src_main_java_ke_university_udscms_administration_repository_ProgrammeRepository_java = @'
package ke.university.udscms.administration.repository;

import ke.university.udscms.administration.entity.Programme;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ProgrammeRepository extends JpaRepository<Programme, UUID> {
    Optional<Programme> findByProgrammeCode(String programmeCode);
    boolean existsByProgrammeCode(String programmeCode);

    @Query("SELECT p FROM Programme p WHERE p.deleted = false AND " +
           "(:departmentId IS NULL OR p.department.departmentId = :departmentId) AND (:search IS NULL OR " +
           "LOWER(p.programmeName) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(p.programmeCode) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Programme> search(@Param("search") String search, @Param("departmentId") UUID departmentId, Pageable pageable);
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\administration\repository\ProgrammeRepository.java" -Content $F_backend_src_main_java_ke_university_udscms_administration_repository_ProgrammeRepository_java

$F_backend_src_main_java_ke_university_udscms_authentication_repository_RoleRepository_java = @'
package ke.university.udscms.authentication.repository;

import ke.university.udscms.authentication.entity.Role;
import ke.university.udscms.authentication.entity.RoleName;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {
    Optional<Role> findByRoleName(String roleName);

    default Optional<Role> findByRoleName(RoleName roleName) {
        return findByRoleName(roleName.name());
    }

    boolean existsByRoleName(String roleName);

    @Query("SELECT r FROM Role r WHERE :search IS NULL OR LOWER(r.roleName) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(r.description) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Role> search(@Param("search") String search, Pageable pageable);

    long countByPermissions_PermissionId(UUID permissionId);
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\authentication\repository\RoleRepository.java" -Content $F_backend_src_main_java_ke_university_udscms_authentication_repository_RoleRepository_java

$F_backend_src_main_java_ke_university_udscms_authentication_repository_PermissionRepository_java = @'
package ke.university.udscms.authentication.repository;

import ke.university.udscms.authentication.entity.Permission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PermissionRepository extends JpaRepository<Permission, UUID> {

    Optional<Permission> findByPermissionName(String permissionName);

    boolean existsByPermissionName(String permissionName);

    @Query("SELECT p FROM Permission p WHERE :search IS NULL OR LOWER(p.permissionName) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(p.description) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Permission> search(@Param("search") String search, Pageable pageable);
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\authentication\repository\PermissionRepository.java" -Content $F_backend_src_main_java_ke_university_udscms_authentication_repository_PermissionRepository_java

$F_backend_src_main_java_ke_university_udscms_authentication_repository_UserAccountRepository_java = @'
package ke.university.udscms.authentication.repository;

import ke.university.udscms.authentication.entity.UserAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {

    Optional<UserAccount> findByUsernameAndDeletedFalse(String username);

    Optional<UserAccount> findByEmailAndDeletedFalse(String email);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    @Query("SELECT u FROM UserAccount u WHERE u.deleted = false AND " +
           "(:search IS NULL OR LOWER(u.username) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<UserAccount> search(@Param("search") String search, Pageable pageable);

    long countByRoles_RoleIdAndDeletedFalse(UUID roleId);
}
'@
Write-ProjectFile -RelativePath "backend\src\main\java\ke\university\udscms\authentication\repository\UserAccountRepository.java" -Content $F_backend_src_main_java_ke_university_udscms_authentication_repository_UserAccountRepository_java

$F_frontend_src_types_administration_ts = @'
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface UserResponse {
  id: string;
  username: string;
  fullName: string;
  email: string;
  departmentName: string | null;
  roles: string[];
  active: boolean;
  lastLogin: string | null;
}

export interface CreateUserRequest {
  username: string;
  fullName: string;
  email: string;
  departmentId?: string | null;
  roles: string[];
}

export interface UpdateUserRequest {
  fullName: string;
  email: string;
  departmentId?: string | null;
  roles: string[];
  active: boolean;
}

export interface RoleResponse {
  id: string;
  roleName: string;
  description: string | null;
  permissions: string[];
  assignedUserCount: number;
}

export interface RoleRequest {
  roleName: string;
  description?: string | null;
  permissionNames: string[];
}

export interface PermissionResponse {
  id: string;
  permissionName: string;
  description: string | null;
  assignedRoleCount: number;
}

export interface PermissionRequest {
  permissionName: string;
  description?: string | null;
}

export interface SchoolResponse {
  id: string;
  schoolCode: string;
  schoolName: string;
  status: string;
}

export interface SchoolRequest {
  schoolCode: string;
  schoolName: string;
}

export interface DepartmentResponse {
  id: string;
  departmentCode: string;
  departmentName: string;
  status: string;
  schoolId: string;
  schoolName: string;
}

export interface DepartmentRequest {
  departmentCode: string;
  departmentName: string;
  schoolId: string;
}

export interface ProgrammeResponse {
  id: string;
  programmeCode: string;
  programmeName: string;
  level: string | null;
  duration: number | null;
  status: string;
  departmentId: string;
  departmentName: string;
}

export interface ProgrammeRequest {
  programmeCode: string;
  programmeName: string;
  level?: string | null;
  duration?: number | null;
  departmentId: string;
}
'@
Write-ProjectFile -RelativePath "frontend\src\types\administration.ts" -Content $F_frontend_src_types_administration_ts

$F_frontend_src_services_userAdminService_ts = @'
import { apiClient } from '@/services/apiClient';
import { CreateUserRequest, PageResponse, UpdateUserRequest, UserResponse } from '@/types/administration';

const BASE_PATH = '/users';

export function searchUsers(search: string | undefined, page = 0, size = 20) {
  return apiClient
    .get<PageResponse<UserResponse>>(BASE_PATH, { params: { search, page, size } })
    .then((res) => res.data);
}

export function getUser(id: string) {
  return apiClient.get<UserResponse>(`${BASE_PATH}/${id}`).then((res) => res.data);
}

export function createUser(request: CreateUserRequest) {
  return apiClient.post<UserResponse>(BASE_PATH, request).then((res) => res.data);
}

export function updateUser(id: string, request: UpdateUserRequest) {
  return apiClient.put<UserResponse>(`${BASE_PATH}/${id}`, request).then((res) => res.data);
}

export function deactivateUser(id: string) {
  return apiClient.patch<void>(`${BASE_PATH}/${id}/deactivate`);
}

export function resetPassword(id: string) {
  return apiClient
    .post<{ temporaryPassword: string }>(`${BASE_PATH}/${id}/reset-password`)
    .then((res) => res.data);
}

export const userAdminService = {
  searchUsers,
  getUser,
  createUser,
  updateUser,
  deactivateUser,
  resetPassword,
};

export default userAdminService;
'@
Write-ProjectFile -RelativePath "frontend\src\services\userAdminService.ts" -Content $F_frontend_src_services_userAdminService_ts

$F_frontend_src_services_roleService_ts = @'
import { apiClient } from '@/services/apiClient';
import { PageResponse, RoleRequest, RoleResponse } from '@/types/administration';

const BASE_PATH = '/roles';

export function listRoles() {
  return apiClient.get<RoleResponse[]>(BASE_PATH).then((res) => res.data);
}

export function searchRoles(search: string | undefined, page = 0, size = 20) {
  return apiClient
    .get<PageResponse<RoleResponse>>(`${BASE_PATH}/search`, { params: { search, page, size } })
    .then((res) => res.data);
}

export function getRole(id: string) {
  return apiClient.get<RoleResponse>(`${BASE_PATH}/${id}`).then((res) => res.data);
}

export function createRole(request: RoleRequest) {
  return apiClient.post<RoleResponse>(BASE_PATH, request).then((res) => res.data);
}

export function updateRole(id: string, request: RoleRequest) {
  return apiClient.put<RoleResponse>(`${BASE_PATH}/${id}`, request).then((res) => res.data);
}

export function deleteRole(id: string) {
  return apiClient.delete<void>(`${BASE_PATH}/${id}`);
}

export const roleService = { listRoles, searchRoles, getRole, createRole, updateRole, deleteRole };
export default roleService;
'@
Write-ProjectFile -RelativePath "frontend\src\services\roleService.ts" -Content $F_frontend_src_services_roleService_ts

$F_frontend_src_services_permissionService_ts = @'
import { apiClient } from '@/services/apiClient';
import { PageResponse, PermissionRequest, PermissionResponse } from '@/types/administration';

const BASE_PATH = '/permissions';

export function listPermissions() {
  return apiClient.get<PermissionResponse[]>(BASE_PATH).then((res) => res.data);
}

export function searchPermissions(search: string | undefined, page = 0, size = 20) {
  return apiClient
    .get<PageResponse<PermissionResponse>>(`${BASE_PATH}/search`, { params: { search, page, size } })
    .then((res) => res.data);
}

export function getPermission(id: string) {
  return apiClient.get<PermissionResponse>(`${BASE_PATH}/${id}`).then((res) => res.data);
}

export function createPermission(request: PermissionRequest) {
  return apiClient.post<PermissionResponse>(BASE_PATH, request).then((res) => res.data);
}

export function updatePermission(id: string, request: PermissionRequest) {
  return apiClient.put<PermissionResponse>(`${BASE_PATH}/${id}`, request).then((res) => res.data);
}

export function deletePermission(id: string) {
  return apiClient.delete<void>(`${BASE_PATH}/${id}`);
}

export const permissionService = {
  listPermissions, searchPermissions, getPermission, createPermission, updatePermission, deletePermission,
};
export default permissionService;
'@
Write-ProjectFile -RelativePath "frontend\src\services\permissionService.ts" -Content $F_frontend_src_services_permissionService_ts

$F_frontend_src_services_organizationService_ts = @'
import { apiClient } from '@/services/apiClient';
import {
  DepartmentRequest, DepartmentResponse, PageResponse, SchoolRequest, SchoolResponse,
} from '@/types/administration';

export function listSchools() {
  return apiClient.get<SchoolResponse[]>('/schools').then((res) => res.data);
}

export function searchSchools(search: string | undefined, page = 0, size = 20) {
  return apiClient
    .get<PageResponse<SchoolResponse>>('/schools/search', { params: { search, page, size } })
    .then((res) => res.data);
}

export function getSchool(id: string) {
  return apiClient.get<SchoolResponse>(`/schools/${id}`).then((res) => res.data);
}

export function createSchool(request: SchoolRequest) {
  return apiClient.post<SchoolResponse>('/schools', request).then((res) => res.data);
}

export function updateSchool(id: string, request: SchoolRequest) {
  return apiClient.put<SchoolResponse>(`/schools/${id}`, request).then((res) => res.data);
}

export function deactivateSchool(id: string) {
  return apiClient.patch<void>(`/schools/${id}/deactivate`);
}

export function listDepartments() {
  return apiClient.get<DepartmentResponse[]>('/departments').then((res) => res.data);
}

export function searchDepartments(search: string | undefined, schoolId: string | undefined, page = 0, size = 20) {
  return apiClient
    .get<PageResponse<DepartmentResponse>>('/departments/search', { params: { search, schoolId, page, size } })
    .then((res) => res.data);
}

export function getDepartment(id: string) {
  return apiClient.get<DepartmentResponse>(`/departments/${id}`).then((res) => res.data);
}

export function createDepartment(request: DepartmentRequest) {
  return apiClient.post<DepartmentResponse>('/departments', request).then((res) => res.data);
}

export function updateDepartment(id: string, request: DepartmentRequest) {
  return apiClient.put<DepartmentResponse>(`/departments/${id}`, request).then((res) => res.data);
}

export function deactivateDepartment(id: string) {
  return apiClient.patch<void>(`/departments/${id}/deactivate`);
}

export const organizationService = {
  listSchools, searchSchools, getSchool, createSchool, updateSchool, deactivateSchool,
  listDepartments, searchDepartments, getDepartment, createDepartment, updateDepartment, deactivateDepartment,
};
export default organizationService;
'@
Write-ProjectFile -RelativePath "frontend\src\services\organizationService.ts" -Content $F_frontend_src_services_organizationService_ts

$F_frontend_src_services_programmeService_ts = @'
import { apiClient } from '@/services/apiClient';
import { PageResponse, ProgrammeRequest, ProgrammeResponse } from '@/types/administration';

const BASE_PATH = '/programmes';

export function listProgrammes() {
  return apiClient.get<ProgrammeResponse[]>(BASE_PATH).then((res) => res.data);
}

export function searchProgrammes(search: string | undefined, departmentId: string | undefined, page = 0, size = 20) {
  return apiClient
    .get<PageResponse<ProgrammeResponse>>(`${BASE_PATH}/search`, { params: { search, departmentId, page, size } })
    .then((res) => res.data);
}

export function getProgramme(id: string) {
  return apiClient.get<ProgrammeResponse>(`${BASE_PATH}/${id}`).then((res) => res.data);
}

export function createProgramme(request: ProgrammeRequest) {
  return apiClient.post<ProgrammeResponse>(BASE_PATH, request).then((res) => res.data);
}

export function updateProgramme(id: string, request: ProgrammeRequest) {
  return apiClient.put<ProgrammeResponse>(`${BASE_PATH}/${id}`, request).then((res) => res.data);
}

export function deactivateProgramme(id: string) {
  return apiClient.patch<void>(`${BASE_PATH}/${id}/deactivate`);
}

export const programmeService = {
  listProgrammes, searchProgrammes, getProgramme, createProgramme, updateProgramme, deactivateProgramme,
};
export default programmeService;
'@
Write-ProjectFile -RelativePath "frontend\src\services\programmeService.ts" -Content $F_frontend_src_services_programmeService_ts

$F_frontend_src_components_ConfirmDialog_tsx = @'
import { Dialog, DialogTitle, DialogContent, DialogContentText, DialogActions, Button } from '@mui/material';

interface ConfirmDialogProps {
  open: boolean;
  title: string;
  message: string;
  confirmLabel?: string;
  confirmColor?: 'error' | 'primary' | 'warning' | 'success';
  onConfirm: () => void;
  onCancel: () => void;
  submitting?: boolean;
}

export default function ConfirmDialog({
  open, title, message, confirmLabel = 'Confirm', confirmColor = 'error', onConfirm, onCancel, submitting,
}: ConfirmDialogProps) {
  return (
    <Dialog open={open} onClose={onCancel} maxWidth="xs" fullWidth>
      <DialogTitle>{title}</DialogTitle>
      <DialogContent>
        <DialogContentText>{message}</DialogContentText>
      </DialogContent>
      <DialogActions>
        <Button onClick={onCancel} disabled={submitting}>Cancel</Button>
        <Button onClick={onConfirm} color={confirmColor} variant="contained" disabled={submitting}>
          {confirmLabel}
        </Button>
      </DialogActions>
    </Dialog>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\components\ConfirmDialog.tsx" -Content $F_frontend_src_components_ConfirmDialog_tsx

$F_frontend_src_pages_AdministrationDashboardPage_tsx = @'
import { Box, Typography, Grid, Card, CardActionArea, CardContent, Stack } from '@mui/material';
import { useNavigate } from 'react-router-dom';
import PeopleIcon from '@mui/icons-material/People';
import AdminPanelSettingsIcon from '@mui/icons-material/AdminPanelSettings';
import VpnKeyIcon from '@mui/icons-material/VpnKey';
import ApartmentIcon from '@mui/icons-material/Apartment';
import AccountBalanceIcon from '@mui/icons-material/AccountBalance';
import SchoolIcon from '@mui/icons-material/School';
import AccountTreeIcon from '@mui/icons-material/AccountTree';

const cards = [
  { title: 'Users', description: 'Manage user accounts and role assignments', icon: <PeopleIcon fontSize="large" />, to: '/administration/users' },
  { title: 'Roles', description: 'Manage roles and their assigned permissions', icon: <AdminPanelSettingsIcon fontSize="large" />, to: '/administration/roles' },
  { title: 'Permissions', description: 'Manage the underlying permission catalogue', icon: <VpnKeyIcon fontSize="large" />, to: '/administration/permissions' },
  { title: 'Schools', description: "Manage the university's schools", icon: <AccountBalanceIcon fontSize="large" />, to: '/administration/schools' },
  { title: 'Departments', description: 'Manage departments and their parent school', icon: <ApartmentIcon fontSize="large" />, to: '/administration/departments' },
  { title: 'Programmes', description: 'Manage academic programmes', icon: <SchoolIcon fontSize="large" />, to: '/administration/programmes' },
  { title: 'Workflow', description: 'Configure clearance workflow definitions', icon: <AccountTreeIcon fontSize="large" />, to: '/administration/workflow' },
];

export default function AdministrationDashboardPage() {
  const navigate = useNavigate();

  return (
    <Box>
      <Typography variant="h5" fontWeight={600} gutterBottom>
        Administration
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
        SCR-012 — configure users, access control, and the academic organizational structure
      </Typography>

      <Grid container spacing={2}>
        {cards.map((card) => (
          <Grid item xs={12} sm={6} md={4} key={card.to}>
            <Card>
              <CardActionArea onClick={() => navigate(card.to)}>
                <CardContent>
                  <Stack direction="row" spacing={2} alignItems="center" sx={{ mb: 1 }}>
                    <Box sx={{ color: 'primary.main' }}>{card.icon}</Box>
                    <Typography variant="h6">{card.title}</Typography>
                  </Stack>
                  <Typography variant="body2" color="text.secondary">
                    {card.description}
                  </Typography>
                </CardContent>
              </CardActionArea>
            </Card>
          </Grid>
        ))}
      </Grid>
    </Box>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\pages\AdministrationDashboardPage.tsx" -Content $F_frontend_src_pages_AdministrationDashboardPage_tsx

$F_frontend_src_pages_RoleManagementPage_tsx = @'
import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert, Stack, TextField, Dialog, DialogTitle,
  DialogContent, DialogActions, Select, MenuItem, OutlinedInput, Checkbox, ListItemText,
  InputLabel, FormControl, IconButton, Tooltip, TablePagination,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import EditIcon from '@mui/icons-material/Edit';
import DeleteIcon from '@mui/icons-material/Delete';
import { roleService } from '@/services/roleService';
import { permissionService } from '@/services/permissionService';
import { PermissionResponse, RoleResponse } from '@/types/administration';
import ConfirmDialog from '@/components/ConfirmDialog';

export default function RoleManagementPage() {
  const [roles, setRoles] = useState<RoleResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [allPermissions, setAllPermissions] = useState<PermissionResponse[]>([]);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editingRole, setEditingRole] = useState<RoleResponse | null>(null);
  const [roleName, setRoleName] = useState('');
  const [description, setDescription] = useState('');
  const [permissionNames, setPermissionNames] = useState<string[]>([]);
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [deleteTarget, setDeleteTarget] = useState<RoleResponse | null>(null);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    setError(null);
    roleService
      .searchRoles(search || undefined, page, rowsPerPage)
      .then((res) => {
        setRoles(res.content);
        setTotalElements(res.totalElements);
      })
      .catch(() => setError('Unable to load roles.'))
      .finally(() => setLoading(false));
  }, [search, page, rowsPerPage]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => { permissionService.listPermissions().then(setAllPermissions); }, []);

  const openCreateDialog = () => {
    setEditingRole(null);
    setRoleName('');
    setDescription('');
    setPermissionNames([]);
    setFormError(null);
    setDialogOpen(true);
  };

  const openEditDialog = (role: RoleResponse) => {
    setEditingRole(role);
    setRoleName(role.roleName);
    setDescription(role.description ?? '');
    setPermissionNames(role.permissions);
    setFormError(null);
    setDialogOpen(true);
  };

  const handleSubmit = async () => {
    setSubmitting(true);
    setFormError(null);
    try {
      if (editingRole) {
        await roleService.updateRole(editingRole.id, { roleName, description, permissionNames });
      } else {
        await roleService.createRole({ roleName, description, permissionNames });
      }
      setDialogOpen(false);
      load();
    } catch (err: any) {
      setFormError(err?.response?.data?.message ?? 'Unable to save role.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleteError(null);
    try {
      await roleService.deleteRole(deleteTarget.id);
      setDeleteTarget(null);
      load();
    } catch (err: any) {
      setDeleteError(err?.response?.data?.message ?? 'Unable to delete role.');
    }
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>Role Management</Typography>
          <Typography variant="body2" color="text.secondary">FR-062, SCR-014</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreateDialog}>
          Add Role
        </Button>
      </Stack>

      <TextField
        label="Search roles"
        value={search}
        onChange={(e) => { setSearch(e.target.value); setPage(0); }}
        size="small"
        sx={{ mb: 2, width: 320 }}
      />

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {deleteError && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setDeleteError(null)}>{deleteError}</Alert>}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <>
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>Role Name</TableCell>
                  <TableCell>Description</TableCell>
                  <TableCell>Permissions</TableCell>
                  <TableCell>Users Assigned</TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {roles.length === 0 && (
                  <TableRow><TableCell colSpan={5} align="center">No roles found.</TableCell></TableRow>
                )}
                {roles.map((role) => (
                  <TableRow key={role.id} hover>
                    <TableCell>{role.roleName}</TableCell>
                    <TableCell>{role.description ?? '—'}</TableCell>
                    <TableCell>
                      {role.permissions.slice(0, 3).map((p) => (
                        <Chip key={p} label={p} size="small" sx={{ mr: 0.5, mb: 0.5 }} />
                      ))}
                      {role.permissions.length > 3 && (
                        <Chip label={`+${role.permissions.length - 3} more`} size="small" variant="outlined" />
                      )}
                    </TableCell>
                    <TableCell>{role.assignedUserCount}</TableCell>
                    <TableCell align="right">
                      <Tooltip title="Edit">
                        <IconButton size="small" onClick={() => openEditDialog(role)}>
                          <EditIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Delete">
                        <IconButton size="small" onClick={() => setDeleteTarget(role)}>
                          <DeleteIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
            <TablePagination
              component="div"
              count={totalElements}
              page={page}
              onPageChange={(_e, newPage) => setPage(newPage)}
              rowsPerPage={rowsPerPage}
              onRowsPerPageChange={(e) => { setRowsPerPage(parseInt(e.target.value, 10)); setPage(0); }}
              rowsPerPageOptions={[5, 10, 25, 50]}
            />
          </>
        )}
      </Paper>

      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} fullWidth maxWidth="sm">
        <DialogTitle>{editingRole ? 'Edit Role' : 'Add Role'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField label="Role Name" value={roleName} onChange={(e) => setRoleName(e.target.value)} fullWidth required />
            <TextField label="Description" value={description} onChange={(e) => setDescription(e.target.value)} fullWidth multiline minRows={2} />
            <FormControl fullWidth>
              <InputLabel>Permissions</InputLabel>
              <Select
                multiple
                value={permissionNames}
                onChange={(e) => setPermissionNames(typeof e.target.value === 'string' ? e.target.value.split(',') : e.target.value)}
                input={<OutlinedInput label="Permissions" />}
                renderValue={(selected) => (selected as string[]).join(', ')}
              >
                {allPermissions.map((perm) => (
                  <MenuItem key={perm.id} value={perm.permissionName}>
                    <Checkbox checked={permissionNames.includes(perm.permissionName)} />
                    <ListItemText primary={perm.permissionName} secondary={perm.description} />
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button
            variant="contained"
            onClick={handleSubmit}
            disabled={submitting || !roleName || permissionNames.length === 0}
          >
            {editingRole ? 'Save' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={!!deleteTarget}
        title="Delete Role"
        message={`Are you sure you want to delete "${deleteTarget?.roleName}"? This cannot be undone.`}
        confirmLabel="Delete"
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </Box>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\pages\RoleManagementPage.tsx" -Content $F_frontend_src_pages_RoleManagementPage_tsx

$F_frontend_src_pages_PermissionManagementPage_tsx = @'
import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, CircularProgress, Alert, Stack, TextField, Dialog, DialogTitle,
  DialogContent, DialogActions, IconButton, Tooltip, TablePagination, Chip,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import EditIcon from '@mui/icons-material/Edit';
import DeleteIcon from '@mui/icons-material/Delete';
import { permissionService } from '@/services/permissionService';
import { PermissionResponse } from '@/types/administration';
import ConfirmDialog from '@/components/ConfirmDialog';

export default function PermissionManagementPage() {
  const [permissions, setPermissions] = useState<PermissionResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<PermissionResponse | null>(null);
  const [permissionName, setPermissionName] = useState('');
  const [description, setDescription] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [deleteTarget, setDeleteTarget] = useState<PermissionResponse | null>(null);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    setError(null);
    permissionService
      .searchPermissions(search || undefined, page, rowsPerPage)
      .then((res) => {
        setPermissions(res.content);
        setTotalElements(res.totalElements);
      })
      .catch(() => setError('Unable to load permissions.'))
      .finally(() => setLoading(false));
  }, [search, page, rowsPerPage]);

  useEffect(() => { load(); }, [load]);

  const openCreateDialog = () => {
    setEditing(null);
    setPermissionName('');
    setDescription('');
    setFormError(null);
    setDialogOpen(true);
  };

  const openEditDialog = (permission: PermissionResponse) => {
    setEditing(permission);
    setPermissionName(permission.permissionName);
    setDescription(permission.description ?? '');
    setFormError(null);
    setDialogOpen(true);
  };

  const handleSubmit = async () => {
    setSubmitting(true);
    setFormError(null);
    try {
      if (editing) {
        await permissionService.updatePermission(editing.id, { permissionName, description });
      } else {
        await permissionService.createPermission({ permissionName, description });
      }
      setDialogOpen(false);
      load();
    } catch (err: any) {
      setFormError(err?.response?.data?.message ?? 'Unable to save permission.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleteError(null);
    try {
      await permissionService.deletePermission(deleteTarget.id);
      setDeleteTarget(null);
      load();
    } catch (err: any) {
      setDeleteError(err?.response?.data?.message ?? 'Unable to delete permission.');
    }
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>Permission Management</Typography>
          <Typography variant="body2" color="text.secondary">SCR-014</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreateDialog}>
          Add Permission
        </Button>
      </Stack>

      <TextField
        label="Search permissions"
        value={search}
        onChange={(e) => { setSearch(e.target.value); setPage(0); }}
        size="small"
        sx={{ mb: 2, width: 320 }}
      />

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {deleteError && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setDeleteError(null)}>{deleteError}</Alert>}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <>
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>Permission Name</TableCell>
                  <TableCell>Description</TableCell>
                  <TableCell>Roles Assigned</TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {permissions.length === 0 && (
                  <TableRow><TableCell colSpan={4} align="center">No permissions found.</TableCell></TableRow>
                )}
                {permissions.map((perm) => (
                  <TableRow key={perm.id} hover>
                    <TableCell><Chip label={perm.permissionName} size="small" /></TableCell>
                    <TableCell>{perm.description ?? '—'}</TableCell>
                    <TableCell>{perm.assignedRoleCount}</TableCell>
                    <TableCell align="right">
                      <Tooltip title="Edit">
                        <IconButton size="small" onClick={() => openEditDialog(perm)}>
                          <EditIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Delete">
                        <IconButton size="small" onClick={() => setDeleteTarget(perm)}>
                          <DeleteIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
            <TablePagination
              component="div"
              count={totalElements}
              page={page}
              onPageChange={(_e, newPage) => setPage(newPage)}
              rowsPerPage={rowsPerPage}
              onRowsPerPageChange={(e) => { setRowsPerPage(parseInt(e.target.value, 10)); setPage(0); }}
              rowsPerPageOptions={[5, 10, 25, 50]}
            />
          </>
        )}
      </Paper>

      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} fullWidth maxWidth="sm">
        <DialogTitle>{editing ? 'Edit Permission' : 'Add Permission'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField label="Permission Name" value={permissionName} onChange={(e) => setPermissionName(e.target.value)} fullWidth required />
            <TextField label="Description" value={description} onChange={(e) => setDescription(e.target.value)} fullWidth multiline minRows={2} />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleSubmit} disabled={submitting || !permissionName}>
            {editing ? 'Save' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={!!deleteTarget}
        title="Delete Permission"
        message={`Are you sure you want to delete "${deleteTarget?.permissionName}"? This cannot be undone.`}
        confirmLabel="Delete"
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </Box>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\pages\PermissionManagementPage.tsx" -Content $F_frontend_src_pages_PermissionManagementPage_tsx

$F_frontend_src_pages_SchoolManagementPage_tsx = @'
import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert, Stack, TextField, Dialog, DialogTitle,
  DialogContent, DialogActions, IconButton, Tooltip, TablePagination,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import EditIcon from '@mui/icons-material/Edit';
import BlockIcon from '@mui/icons-material/Block';
import { organizationService } from '@/services/organizationService';
import { SchoolResponse } from '@/types/administration';
import ConfirmDialog from '@/components/ConfirmDialog';

export default function SchoolManagementPage() {
  const [schools, setSchools] = useState<SchoolResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<SchoolResponse | null>(null);
  const [schoolCode, setSchoolCode] = useState('');
  const [schoolName, setSchoolName] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [deactivateTarget, setDeactivateTarget] = useState<SchoolResponse | null>(null);
  const [deactivateError, setDeactivateError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    setError(null);
    organizationService
      .searchSchools(search || undefined, page, rowsPerPage)
      .then((res) => {
        setSchools(res.content);
        setTotalElements(res.totalElements);
      })
      .catch(() => setError('Unable to load schools.'))
      .finally(() => setLoading(false));
  }, [search, page, rowsPerPage]);

  useEffect(() => { load(); }, [load]);

  const openCreateDialog = () => {
    setEditing(null);
    setSchoolCode('');
    setSchoolName('');
    setFormError(null);
    setDialogOpen(true);
  };

  const openEditDialog = (school: SchoolResponse) => {
    setEditing(school);
    setSchoolCode(school.schoolCode);
    setSchoolName(school.schoolName);
    setFormError(null);
    setDialogOpen(true);
  };

  const handleSubmit = async () => {
    setSubmitting(true);
    setFormError(null);
    try {
      if (editing) {
        await organizationService.updateSchool(editing.id, { schoolCode, schoolName });
      } else {
        await organizationService.createSchool({ schoolCode, schoolName });
      }
      setDialogOpen(false);
      load();
    } catch (err: any) {
      setFormError(err?.response?.data?.message ?? 'Unable to save school.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeactivate = async () => {
    if (!deactivateTarget) return;
    setDeactivateError(null);
    try {
      await organizationService.deactivateSchool(deactivateTarget.id);
      setDeactivateTarget(null);
      load();
    } catch (err: any) {
      setDeactivateError(err?.response?.data?.message ?? 'Unable to deactivate school.');
    }
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>School Management</Typography>
          <Typography variant="body2" color="text.secondary">SCR-015</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreateDialog}>
          Add School
        </Button>
      </Stack>

      <TextField
        label="Search schools"
        value={search}
        onChange={(e) => { setSearch(e.target.value); setPage(0); }}
        size="small"
        sx={{ mb: 2, width: 320 }}
      />

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {deactivateError && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setDeactivateError(null)}>{deactivateError}</Alert>}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <>
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>Code</TableCell>
                  <TableCell>School Name</TableCell>
                  <TableCell>Status</TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {schools.length === 0 && (
                  <TableRow><TableCell colSpan={4} align="center">No schools found.</TableCell></TableRow>
                )}
                {schools.map((school) => (
                  <TableRow key={school.id} hover>
                    <TableCell>{school.schoolCode}</TableCell>
                    <TableCell>{school.schoolName}</TableCell>
                    <TableCell>
                      <Chip label={school.status} size="small" color={school.status === 'ACTIVE' ? 'success' : 'default'} />
                    </TableCell>
                    <TableCell align="right">
                      <Tooltip title="Edit">
                        <IconButton size="small" onClick={() => openEditDialog(school)}>
                          <EditIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Deactivate">
                        <IconButton size="small" onClick={() => setDeactivateTarget(school)} disabled={school.status !== 'ACTIVE'}>
                          <BlockIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
            <TablePagination
              component="div"
              count={totalElements}
              page={page}
              onPageChange={(_e, newPage) => setPage(newPage)}
              rowsPerPage={rowsPerPage}
              onRowsPerPageChange={(e) => { setRowsPerPage(parseInt(e.target.value, 10)); setPage(0); }}
              rowsPerPageOptions={[5, 10, 25, 50]}
            />
          </>
        )}
      </Paper>

      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} fullWidth maxWidth="sm">
        <DialogTitle>{editing ? 'Edit School' : 'Add School'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField
              label="School Code"
              value={schoolCode}
              onChange={(e) => setSchoolCode(e.target.value)}
              fullWidth
              required
              disabled={!!editing}
            />
            <TextField label="School Name" value={schoolName} onChange={(e) => setSchoolName(e.target.value)} fullWidth required />
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button variant="contained" onClick={handleSubmit} disabled={submitting || !schoolCode || !schoolName}>
            {editing ? 'Save' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={!!deactivateTarget}
        title="Deactivate School"
        message={`Are you sure you want to deactivate "${deactivateTarget?.schoolName}"? It must have no active departments.`}
        confirmLabel="Deactivate"
        confirmColor="warning"
        onConfirm={handleDeactivate}
        onCancel={() => setDeactivateTarget(null)}
      />
    </Box>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\pages\SchoolManagementPage.tsx" -Content $F_frontend_src_pages_SchoolManagementPage_tsx

$F_frontend_src_pages_DepartmentManagementPage_tsx = @'
import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert, Stack, TextField, Dialog, DialogTitle,
  DialogContent, DialogActions, IconButton, Tooltip, TablePagination, MenuItem,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import EditIcon from '@mui/icons-material/Edit';
import BlockIcon from '@mui/icons-material/Block';
import { organizationService } from '@/services/organizationService';
import { DepartmentResponse, SchoolResponse } from '@/types/administration';
import ConfirmDialog from '@/components/ConfirmDialog';

export default function DepartmentManagementPage() {
  const [departments, setDepartments] = useState<DepartmentResponse[]>([]);
  const [schools, setSchools] = useState<SchoolResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [search, setSearch] = useState('');
  const [schoolFilter, setSchoolFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<DepartmentResponse | null>(null);
  const [departmentCode, setDepartmentCode] = useState('');
  const [departmentName, setDepartmentName] = useState('');
  const [formSchoolId, setFormSchoolId] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [deactivateTarget, setDeactivateTarget] = useState<DepartmentResponse | null>(null);
  const [deactivateError, setDeactivateError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    setError(null);
    organizationService
      .searchDepartments(search || undefined, schoolFilter || undefined, page, rowsPerPage)
      .then((res) => {
        setDepartments(res.content);
        setTotalElements(res.totalElements);
      })
      .catch(() => setError('Unable to load departments.'))
      .finally(() => setLoading(false));
  }, [search, schoolFilter, page, rowsPerPage]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => { organizationService.listSchools().then(setSchools); }, []);

  const openCreateDialog = () => {
    setEditing(null);
    setDepartmentCode('');
    setDepartmentName('');
    setFormSchoolId('');
    setFormError(null);
    setDialogOpen(true);
  };

  const openEditDialog = (department: DepartmentResponse) => {
    setEditing(department);
    setDepartmentCode(department.departmentCode);
    setDepartmentName(department.departmentName);
    setFormSchoolId(department.schoolId);
    setFormError(null);
    setDialogOpen(true);
  };

  const handleSubmit = async () => {
    setSubmitting(true);
    setFormError(null);
    try {
      if (editing) {
        await organizationService.updateDepartment(editing.id, { departmentCode, departmentName, schoolId: formSchoolId });
      } else {
        await organizationService.createDepartment({ departmentCode, departmentName, schoolId: formSchoolId });
      }
      setDialogOpen(false);
      load();
    } catch (err: any) {
      setFormError(err?.response?.data?.message ?? 'Unable to save department.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeactivate = async () => {
    if (!deactivateTarget) return;
    setDeactivateError(null);
    try {
      await organizationService.deactivateDepartment(deactivateTarget.id);
      setDeactivateTarget(null);
      load();
    } catch (err: any) {
      setDeactivateError(err?.response?.data?.message ?? 'Unable to deactivate department.');
    }
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>Department Management</Typography>
          <Typography variant="body2" color="text.secondary">FR-063, SCR-015</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreateDialog}>
          Add Department
        </Button>
      </Stack>

      <Stack direction="row" spacing={2} sx={{ mb: 2 }}>
        <TextField
          label="Search departments"
          value={search}
          onChange={(e) => { setSearch(e.target.value); setPage(0); }}
          size="small"
          sx={{ width: 320 }}
        />
        <TextField
          select
          label="Filter by School"
          value={schoolFilter}
          onChange={(e) => { setSchoolFilter(e.target.value); setPage(0); }}
          size="small"
          sx={{ width: 260 }}
        >
          <MenuItem value="">All Schools</MenuItem>
          {schools.map((s) => (
            <MenuItem key={s.id} value={s.id}>{s.schoolName}</MenuItem>
          ))}
        </TextField>
      </Stack>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {deactivateError && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setDeactivateError(null)}>{deactivateError}</Alert>}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <>
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>Code</TableCell>
                  <TableCell>Department Name</TableCell>
                  <TableCell>School</TableCell>
                  <TableCell>Status</TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {departments.length === 0 && (
                  <TableRow><TableCell colSpan={5} align="center">No departments found.</TableCell></TableRow>
                )}
                {departments.map((dept) => (
                  <TableRow key={dept.id} hover>
                    <TableCell>{dept.departmentCode}</TableCell>
                    <TableCell>{dept.departmentName}</TableCell>
                    <TableCell>{dept.schoolName}</TableCell>
                    <TableCell>
                      <Chip label={dept.status} size="small" color={dept.status === 'ACTIVE' ? 'success' : 'default'} />
                    </TableCell>
                    <TableCell align="right">
                      <Tooltip title="Edit">
                        <IconButton size="small" onClick={() => openEditDialog(dept)}>
                          <EditIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Deactivate">
                        <IconButton size="small" onClick={() => setDeactivateTarget(dept)} disabled={dept.status !== 'ACTIVE'}>
                          <BlockIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
            <TablePagination
              component="div"
              count={totalElements}
              page={page}
              onPageChange={(_e, newPage) => setPage(newPage)}
              rowsPerPage={rowsPerPage}
              onRowsPerPageChange={(e) => { setRowsPerPage(parseInt(e.target.value, 10)); setPage(0); }}
              rowsPerPageOptions={[5, 10, 25, 50]}
            />
          </>
        )}
      </Paper>

      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} fullWidth maxWidth="sm">
        <DialogTitle>{editing ? 'Edit Department' : 'Add Department'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField
              label="Department Code"
              value={departmentCode}
              onChange={(e) => setDepartmentCode(e.target.value)}
              fullWidth
              required
              disabled={!!editing}
            />
            <TextField label="Department Name" value={departmentName} onChange={(e) => setDepartmentName(e.target.value)} fullWidth required />
            <TextField select label="School" value={formSchoolId} onChange={(e) => setFormSchoolId(e.target.value)} fullWidth required>
              {schools.map((s) => (
                <MenuItem key={s.id} value={s.id}>{s.schoolName}</MenuItem>
              ))}
            </TextField>
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button
            variant="contained"
            onClick={handleSubmit}
            disabled={submitting || !departmentCode || !departmentName || !formSchoolId}
          >
            {editing ? 'Save' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={!!deactivateTarget}
        title="Deactivate Department"
        message={`Are you sure you want to deactivate "${deactivateTarget?.departmentName}"?`}
        confirmLabel="Deactivate"
        confirmColor="warning"
        onConfirm={handleDeactivate}
        onCancel={() => setDeactivateTarget(null)}
      />
    </Box>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\pages\DepartmentManagementPage.tsx" -Content $F_frontend_src_pages_DepartmentManagementPage_tsx

$F_frontend_src_pages_ProgrammeManagementPage_tsx = @'
import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert, Stack, TextField, Dialog, DialogTitle,
  DialogContent, DialogActions, IconButton, Tooltip, TablePagination, MenuItem,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import EditIcon from '@mui/icons-material/Edit';
import BlockIcon from '@mui/icons-material/Block';
import { programmeService } from '@/services/programmeService';
import { organizationService } from '@/services/organizationService';
import { DepartmentResponse, ProgrammeResponse } from '@/types/administration';
import ConfirmDialog from '@/components/ConfirmDialog';

export default function ProgrammeManagementPage() {
  const [programmes, setProgrammes] = useState<ProgrammeResponse[]>([]);
  const [departments, setDepartments] = useState<DepartmentResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [search, setSearch] = useState('');
  const [departmentFilter, setDepartmentFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [editing, setEditing] = useState<ProgrammeResponse | null>(null);
  const [programmeCode, setProgrammeCode] = useState('');
  const [programmeName, setProgrammeName] = useState('');
  const [level, setLevel] = useState('');
  const [duration, setDuration] = useState('');
  const [formDepartmentId, setFormDepartmentId] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  const [deactivateTarget, setDeactivateTarget] = useState<ProgrammeResponse | null>(null);
  const [deactivateError, setDeactivateError] = useState<string | null>(null);

  const load = useCallback(() => {
    setLoading(true);
    setError(null);
    programmeService
      .searchProgrammes(search || undefined, departmentFilter || undefined, page, rowsPerPage)
      .then((res) => {
        setProgrammes(res.content);
        setTotalElements(res.totalElements);
      })
      .catch(() => setError('Unable to load programmes.'))
      .finally(() => setLoading(false));
  }, [search, departmentFilter, page, rowsPerPage]);

  useEffect(() => { load(); }, [load]);
  useEffect(() => { organizationService.listDepartments().then(setDepartments); }, []);

  const openCreateDialog = () => {
    setEditing(null);
    setProgrammeCode('');
    setProgrammeName('');
    setLevel('');
    setDuration('');
    setFormDepartmentId('');
    setFormError(null);
    setDialogOpen(true);
  };

  const openEditDialog = (programme: ProgrammeResponse) => {
    setEditing(programme);
    setProgrammeCode(programme.programmeCode);
    setProgrammeName(programme.programmeName);
    setLevel(programme.level ?? '');
    setDuration(programme.duration != null ? String(programme.duration) : '');
    setFormDepartmentId(programme.departmentId);
    setFormError(null);
    setDialogOpen(true);
  };

  const handleSubmit = async () => {
    setSubmitting(true);
    setFormError(null);
    const payload = {
      programmeCode,
      programmeName,
      level: level || null,
      duration: duration ? Number(duration) : null,
      departmentId: formDepartmentId,
    };
    try {
      if (editing) {
        await programmeService.updateProgramme(editing.id, payload);
      } else {
        await programmeService.createProgramme(payload);
      }
      setDialogOpen(false);
      load();
    } catch (err: any) {
      setFormError(err?.response?.data?.message ?? 'Unable to save programme.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeactivate = async () => {
    if (!deactivateTarget) return;
    setDeactivateError(null);
    try {
      await programmeService.deactivateProgramme(deactivateTarget.id);
      setDeactivateTarget(null);
      load();
    } catch (err: any) {
      setDeactivateError(err?.response?.data?.message ?? 'Unable to deactivate programme.');
    }
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>Programme Management</Typography>
          <Typography variant="body2" color="text.secondary">SCR-015-adjacent</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={openCreateDialog}>
          Add Programme
        </Button>
      </Stack>

      <Stack direction="row" spacing={2} sx={{ mb: 2 }}>
        <TextField
          label="Search programmes"
          value={search}
          onChange={(e) => { setSearch(e.target.value); setPage(0); }}
          size="small"
          sx={{ width: 320 }}
        />
        <TextField
          select
          label="Filter by Department"
          value={departmentFilter}
          onChange={(e) => { setDepartmentFilter(e.target.value); setPage(0); }}
          size="small"
          sx={{ width: 260 }}
        >
          <MenuItem value="">All Departments</MenuItem>
          {departments.map((d) => (
            <MenuItem key={d.id} value={d.id}>{d.departmentName}</MenuItem>
          ))}
        </TextField>
      </Stack>

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {deactivateError && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setDeactivateError(null)}>{deactivateError}</Alert>}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <>
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>Code</TableCell>
                  <TableCell>Programme Name</TableCell>
                  <TableCell>Department</TableCell>
                  <TableCell>Level</TableCell>
                  <TableCell>Status</TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {programmes.length === 0 && (
                  <TableRow><TableCell colSpan={6} align="center">No programmes found.</TableCell></TableRow>
                )}
                {programmes.map((prog) => (
                  <TableRow key={prog.id} hover>
                    <TableCell>{prog.programmeCode}</TableCell>
                    <TableCell>{prog.programmeName}</TableCell>
                    <TableCell>{prog.departmentName}</TableCell>
                    <TableCell>{prog.level ?? '—'}</TableCell>
                    <TableCell>
                      <Chip label={prog.status} size="small" color={prog.status === 'ACTIVE' ? 'success' : 'default'} />
                    </TableCell>
                    <TableCell align="right">
                      <Tooltip title="Edit">
                        <IconButton size="small" onClick={() => openEditDialog(prog)}>
                          <EditIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Deactivate">
                        <IconButton size="small" onClick={() => setDeactivateTarget(prog)} disabled={prog.status !== 'ACTIVE'}>
                          <BlockIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
            <TablePagination
              component="div"
              count={totalElements}
              page={page}
              onPageChange={(_e, newPage) => setPage(newPage)}
              rowsPerPage={rowsPerPage}
              onRowsPerPageChange={(e) => { setRowsPerPage(parseInt(e.target.value, 10)); setPage(0); }}
              rowsPerPageOptions={[5, 10, 25, 50]}
            />
          </>
        )}
      </Paper>

      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} fullWidth maxWidth="sm">
        <DialogTitle>{editing ? 'Edit Programme' : 'Add Programme'}</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            {formError && <Alert severity="error">{formError}</Alert>}
            <TextField
              label="Programme Code"
              value={programmeCode}
              onChange={(e) => setProgrammeCode(e.target.value)}
              fullWidth
              required
              disabled={!!editing}
            />
            <TextField label="Programme Name" value={programmeName} onChange={(e) => setProgrammeName(e.target.value)} fullWidth required />
            <TextField label="Level" value={level} onChange={(e) => setLevel(e.target.value)} fullWidth placeholder="e.g. Undergraduate" />
            <TextField
              label="Duration (years)"
              value={duration}
              onChange={(e) => setDuration(e.target.value.replace(/\D/g, ''))}
              fullWidth
            />
            <TextField select label="Department" value={formDepartmentId} onChange={(e) => setFormDepartmentId(e.target.value)} fullWidth required>
              {departments.map((d) => (
                <MenuItem key={d.id} value={d.id}>{d.departmentName}</MenuItem>
              ))}
            </TextField>
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button
            variant="contained"
            onClick={handleSubmit}
            disabled={submitting || !programmeCode || !programmeName || !formDepartmentId}
          >
            {editing ? 'Save' : 'Create'}
          </Button>
        </DialogActions>
      </Dialog>

      <ConfirmDialog
        open={!!deactivateTarget}
        title="Deactivate Programme"
        message={`Are you sure you want to deactivate "${deactivateTarget?.programmeName}"?`}
        confirmLabel="Deactivate"
        confirmColor="warning"
        onConfirm={handleDeactivate}
        onCancel={() => setDeactivateTarget(null)}
      />
    </Box>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\pages\ProgrammeManagementPage.tsx" -Content $F_frontend_src_pages_ProgrammeManagementPage_tsx

$F_frontend_src_pages_UserManagementPage_tsx = @'
import { useEffect, useState, useCallback } from 'react';
import {
  Box, Typography, Paper, Table, TableHead, TableRow, TableCell, TableBody,
  Button, Chip, CircularProgress, Alert, Dialog, DialogTitle, DialogContent,
  DialogActions, TextField, Stack, MenuItem, Select, OutlinedInput, Checkbox,
  ListItemText, InputLabel, FormControl, IconButton, Tooltip, TablePagination,
} from '@mui/material';
import AddIcon from '@mui/icons-material/Add';
import LockResetIcon from '@mui/icons-material/LockReset';
import BlockIcon from '@mui/icons-material/Block';
import { userAdminService } from '@/services/userAdminService';
import { UserResponse } from '@/types/administration';

const ALL_ROLES = ['STUDENT', 'DEPARTMENT_OFFICER', 'FINANCE_OFFICER', 'REGISTRAR', 'ADMINISTRATOR', 'INTERNAL_AUDITOR'];

export default function UserManagementPage() {
  const [users, setUsers] = useState<UserResponse[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [tempPassword, setTempPassword] = useState<string | null>(null);

  const [dialogOpen, setDialogOpen] = useState(false);
  const [username, setUsername] = useState('');
  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [roles, setRoles] = useState<string[]>([]);
  const [submitting, setSubmitting] = useState(false);

  const loadUsers = useCallback(() => {
    setLoading(true);
    userAdminService
      .searchUsers(search || undefined, page, rowsPerPage)
      .then((res) => {
        setUsers(res.content);
        setTotalElements(res.totalElements);
      })
      .catch(() => setError('Unable to load users.'))
      .finally(() => setLoading(false));
  }, [search, page, rowsPerPage]);

  useEffect(() => { loadUsers(); }, [loadUsers]);

  const resetForm = () => {
    setUsername(''); setFullName(''); setEmail(''); setRoles([]);
  };

  const handleCreate = async () => {
    setSubmitting(true);
    setError(null);
    try {
      await userAdminService.createUser({ username, fullName, email, roles });
      setDialogOpen(false);
      resetForm();
      loadUsers();
    } catch (err: any) {
      setError(err?.response?.data?.message ?? 'Unable to create user.');
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeactivate = async (id: string) => {
    await userAdminService.deactivateUser(id);
    loadUsers();
  };

  const handleResetPassword = async (id: string) => {
    const res = await userAdminService.resetPassword(id);
    setTempPassword(res.temporaryPassword);
  };

  return (
    <Box>
      <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
        <Box>
          <Typography variant="h5" fontWeight={600}>User Management</Typography>
          <Typography variant="body2" color="text.secondary">FR-061, FR-062, FR-067, SCR-013</Typography>
        </Box>
        <Button variant="contained" startIcon={<AddIcon />} onClick={() => setDialogOpen(true)}>
          Add User
        </Button>
      </Stack>

      <TextField
        label="Search users"
        value={search}
        onChange={(e) => { setSearch(e.target.value); setPage(0); }}
        size="small"
        sx={{ mb: 2, width: 320 }}
      />

      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      {tempPassword && (
        <Alert severity="info" sx={{ mb: 2 }} onClose={() => setTempPassword(null)}>
          Temporary password: <strong>{tempPassword}</strong> — share this securely with the user.
        </Alert>
      )}

      <Paper>
        {loading ? (
          <Box sx={{ p: 4, textAlign: 'center' }}><CircularProgress /></Box>
        ) : (
          <>
            <Table>
              <TableHead>
                <TableRow>
                  <TableCell>Username</TableCell>
                  <TableCell>Full Name</TableCell>
                  <TableCell>Email</TableCell>
                  <TableCell>Department</TableCell>
                  <TableCell>Roles</TableCell>
                  <TableCell>Status</TableCell>
                  <TableCell align="right">Actions</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {users.length === 0 && (
                  <TableRow><TableCell colSpan={7} align="center">No users found.</TableCell></TableRow>
                )}
                {users.map((u) => (
                  <TableRow key={u.id} hover>
                    <TableCell>{u.username}</TableCell>
                    <TableCell>{u.fullName}</TableCell>
                    <TableCell>{u.email}</TableCell>
                    <TableCell>{u.departmentName ?? '—'}</TableCell>
                    <TableCell>
                      {u.roles.map((r) => <Chip key={r} label={r} size="small" sx={{ mr: 0.5, mb: 0.5 }} />)}
                    </TableCell>
                    <TableCell>
                      <Chip label={u.active ? 'Active' : 'Inactive'} color={u.active ? 'success' : 'default'} size="small" />
                    </TableCell>
                    <TableCell align="right">
                      <Tooltip title="Reset Password">
                        <IconButton size="small" onClick={() => handleResetPassword(u.id)}>
                          <LockResetIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                      <Tooltip title="Deactivate">
                        <IconButton size="small" onClick={() => handleDeactivate(u.id)} disabled={!u.active}>
                          <BlockIcon fontSize="small" />
                        </IconButton>
                      </Tooltip>
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
            <TablePagination
              component="div"
              count={totalElements}
              page={page}
              onPageChange={(_e, newPage) => setPage(newPage)}
              rowsPerPage={rowsPerPage}
              onRowsPerPageChange={(e) => { setRowsPerPage(parseInt(e.target.value, 10)); setPage(0); }}
              rowsPerPageOptions={[5, 10, 25, 50]}
            />
          </>
        )}
      </Paper>

      <Dialog open={dialogOpen} onClose={() => setDialogOpen(false)} fullWidth maxWidth="sm">
        <DialogTitle>Add User</DialogTitle>
        <DialogContent>
          <Stack spacing={2} sx={{ mt: 1 }}>
            <TextField label="Username" value={username} onChange={(e) => setUsername(e.target.value)} fullWidth />
            <TextField label="Full Name" value={fullName} onChange={(e) => setFullName(e.target.value)} fullWidth />
            <TextField label="Email" value={email} onChange={(e) => setEmail(e.target.value)} fullWidth />
            <FormControl fullWidth>
              <InputLabel>Roles</InputLabel>
              <Select
                multiple
                value={roles}
                onChange={(e) => setRoles(typeof e.target.value === 'string' ? e.target.value.split(',') : e.target.value)}
                input={<OutlinedInput label="Roles" />}
                renderValue={(selected) => (selected as string[]).join(', ')}
              >
                {ALL_ROLES.map((role) => (
                  <MenuItem key={role} value={role}>
                    <Checkbox checked={roles.includes(role)} />
                    <ListItemText primary={role} />
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
          </Stack>
        </DialogContent>
        <DialogActions>
          <Button onClick={() => setDialogOpen(false)}>Cancel</Button>
          <Button
            variant="contained"
            onClick={handleCreate}
            disabled={submitting || !username || !fullName || !email || roles.length === 0}
          >
            Create
          </Button>
        </DialogActions>
      </Dialog>
    </Box>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\pages\UserManagementPage.tsx" -Content $F_frontend_src_pages_UserManagementPage_tsx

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

          <Route path="/reports" element={<PlaceholderPage title="Reports" />} />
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

$F_frontend_src_app_AppLayout_tsx = @'
import { useEffect, useState } from 'react';
import { Outlet, useNavigate, Link as RouterLink } from 'react-router-dom';
import {
  AppBar, Toolbar, Typography, IconButton, Drawer, List, ListItemButton,
  ListItemIcon, ListItemText, Box, Menu, MenuItem, Avatar, Badge,
} from '@mui/material';
import MenuIcon from '@mui/icons-material/Menu';
import DashboardIcon from '@mui/icons-material/Dashboard';
import AssignmentIcon from '@mui/icons-material/Assignment';
import NotificationsIcon from '@mui/icons-material/Notifications';
import BarChartIcon from '@mui/icons-material/BarChart';
import SettingsIcon from '@mui/icons-material/Settings';
import LogoutIcon from '@mui/icons-material/Logout';
import AdminPanelSettingsIcon from '@mui/icons-material/AdminPanelSettings';
import PeopleIcon from '@mui/icons-material/People';
import VpnKeyIcon from '@mui/icons-material/VpnKey';
import AccountBalanceIcon from '@mui/icons-material/AccountBalance';
import ApartmentIcon from '@mui/icons-material/Apartment';
import SchoolIcon from '@mui/icons-material/School';
import { useAppDispatch, useAppSelector } from '@/hooks/redux';
import { logout } from '@/authentication/authSlice';
import { notificationService } from '@/services/notificationService';

const DRAWER_WIDTH = 260;

export default function AppLayout() {
  const [drawerOpen, setDrawerOpen] = useState(true);
  const [anchorEl, setAnchorEl] = useState<null | HTMLElement>(null);
  const [unreadCount, setUnreadCount] = useState(0);
  const user = useAppSelector((state) => state.auth.user);
  const dispatch = useAppDispatch();
  const navigate = useNavigate();

  useEffect(() => {
    let cancelled = false;
    const loadUnreadCount = () => {
      notificationService
        .getUnreadCount()
        .then((count) => { if (!cancelled) setUnreadCount(count); })
        .catch(() => { /* non-fatal: header badge simply stays at last known value */ });
    };
    loadUnreadCount();
    const interval = setInterval(loadUnreadCount, 60000);
    return () => { cancelled = true; clearInterval(interval); };
  }, []);

  const handleLogout = () => {
    dispatch(logout());
    navigate('/login');
  };

  const navItems = [
    { label: 'Dashboard', icon: <DashboardIcon />, to: '/dashboard', roles: null },
    { label: 'My Clearance', icon: <AssignmentIcon />, to: '/clearance', roles: ['STUDENT'] },
    { label: 'Department Queue', icon: <AssignmentIcon />, to: '/department', roles: ['DEPARTMENT_OFFICER', 'ADMINISTRATOR'] },
    { label: 'Finance Queue', icon: <AssignmentIcon />, to: '/finance', roles: ['FINANCE_OFFICER', 'ADMINISTRATOR'] },
    { label: 'Registrar Queue', icon: <AssignmentIcon />, to: '/registrar', roles: ['REGISTRAR', 'ADMINISTRATOR'] },
    { label: 'Import Students', icon: <AssignmentIcon />, to: '/imports/students', roles: ['REGISTRAR', 'ADMINISTRATOR'] },
    { label: 'Import Finance', icon: <AssignmentIcon />, to: '/imports/finance', roles: ['FINANCE_OFFICER', 'ADMINISTRATOR'] },
    { label: 'Reports', icon: <BarChartIcon />, to: '/reports', roles: ['REGISTRAR', 'FINANCE_OFFICER', 'DEPARTMENT_OFFICER', 'ADMINISTRATOR', 'INTERNAL_AUDITOR'] },
    { label: 'Administration', icon: <AdminPanelSettingsIcon />, to: '/administration', roles: ['ADMINISTRATOR'] },
    { label: 'Users', icon: <PeopleIcon />, to: '/administration/users', roles: ['ADMINISTRATOR'] },
    { label: 'Roles', icon: <AdminPanelSettingsIcon />, to: '/administration/roles', roles: ['ADMINISTRATOR'] },
    { label: 'Permissions', icon: <VpnKeyIcon />, to: '/administration/permissions', roles: ['ADMINISTRATOR'] },
    { label: 'Schools', icon: <AccountBalanceIcon />, to: '/administration/schools', roles: ['ADMINISTRATOR'] },
    { label: 'Departments', icon: <ApartmentIcon />, to: '/administration/departments', roles: ['ADMINISTRATOR'] },
    { label: 'Programmes', icon: <SchoolIcon />, to: '/administration/programmes', roles: ['ADMINISTRATOR'] },
    { label: 'Audit Log', icon: <SettingsIcon />, to: '/audit', roles: ['INTERNAL_AUDITOR', 'ADMINISTRATOR'] },
    { label: 'Notifications', icon: <NotificationsIcon />, to: '/notifications', roles: null },
    { label: 'My Profile', icon: <SettingsIcon />, to: '/settings', roles: null },
  ].filter((item) => !item.roles || item.roles.some((r) => user?.roles.includes(r)));

  return (
    <Box sx={{ display: 'flex' }}>
      <AppBar position="fixed" sx={{ zIndex: (t) => t.zIndex.drawer + 1 }}>
        <Toolbar>
          <IconButton color="inherit" onClick={() => setDrawerOpen(!drawerOpen)} edge="start" sx={{ mr: 2 }}>
            <MenuIcon />
          </IconButton>
          <Typography variant="h6" sx={{ flexGrow: 1 }}>
            UDSCMS
          </Typography>
          <IconButton color="inherit" onClick={() => navigate('/notifications')}>
            <Badge color="warning" badgeContent={unreadCount} max={99}>
              <NotificationsIcon />
            </Badge>
          </IconButton>
          <IconButton onClick={(e) => setAnchorEl(e.currentTarget)} sx={{ ml: 1 }}>
            <Avatar sx={{ width: 32, height: 32, bgcolor: 'secondary.main' }}>
              {user?.name?.charAt(0) ?? 'U'}
            </Avatar>
          </IconButton>
          <Menu anchorEl={anchorEl} open={!!anchorEl} onClose={() => setAnchorEl(null)}>
            <MenuItem disabled>{user?.name}</MenuItem>
            <MenuItem onClick={handleLogout}>
              <LogoutIcon fontSize="small" sx={{ mr: 1 }} /> Logout
            </MenuItem>
          </Menu>
        </Toolbar>
      </AppBar>

      <Drawer
        variant="persistent"
        open={drawerOpen}
        sx={{ width: drawerOpen ? DRAWER_WIDTH : 0, flexShrink: 0,
          '& .MuiDrawer-paper': { width: DRAWER_WIDTH, boxSizing: 'border-box' } }}
      >
        <Toolbar />
        <List>
          {navItems.map((item) => (
            <ListItemButton key={item.to} component={RouterLink} to={item.to}>
              <ListItemIcon>{item.icon}</ListItemIcon>
              <ListItemText primary={item.label} />
            </ListItemButton>
          ))}
        </List>
      </Drawer>

      <Box component="main" sx={{ flexGrow: 1, p: 3 }}>
        <Toolbar />
        <Outlet />
      </Box>
    </Box>
  );
}
'@
Write-ProjectFile -RelativePath "frontend\src\app\AppLayout.tsx" -Content $F_frontend_src_app_AppLayout_tsx

Write-Host ""
Write-Host "=== Building backend ===" -ForegroundColor Green
Push-Location (Join-Path $ProjectRoot "backend")
mvn clean compile
$BackendExit = $LASTEXITCODE
Pop-Location
if ($BackendExit -ne 0) {
    Write-Host "Backend compilation failed (exit code $BackendExit). Review the Maven output above." -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "=== Building frontend ===" -ForegroundColor Green
Push-Location (Join-Path $ProjectRoot "frontend")
npm install
if ($LASTEXITCODE -ne 0) {
    Write-Host "npm install failed (exit code $LASTEXITCODE)." -ForegroundColor Red
    Pop-Location
    exit 1
}
npm run build
$FrontendExit = $LASTEXITCODE
Pop-Location
if ($FrontendExit -ne 0) {
    Write-Host "Frontend build failed (exit code $FrontendExit). Review the npm output above." -ForegroundColor Red
    exit 1
}

Write-Host "Enterprise Administration Module completed successfully."
