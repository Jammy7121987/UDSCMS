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
