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
