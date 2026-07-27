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
 * UDSCMS-009 Section 11 â€” ADM-005 Roles, ADM-006 Permissions.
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