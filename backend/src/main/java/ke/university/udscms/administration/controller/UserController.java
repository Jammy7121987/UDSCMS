package ke.university.udscms.administration.controller;

import jakarta.validation.Valid;
import ke.university.udscms.administration.dto.CreateUserRequest;
import ke.university.udscms.administration.dto.UpdateUserRequest;
import ke.university.udscms.administration.dto.UserResponse;
import ke.university.udscms.administration.service.UserManagementService;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.security.CurrentUser;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 * UDSCMS-009 Section 11 â€” Administration API (users). SCR-013 User Management.
 */
@RestController
@RequestMapping("/users")
public class UserController {

    private final UserManagementService userManagementService;

    public UserController(UserManagementService userManagementService) {
        this.userManagementService = userManagementService;
    }

    /**
     * SCR-022 User Profile. Any authenticated user may view their own
     * account â€” distinct from GET /users/{id} which is Administrator-only
     * (see SecurityConfig: "/users/me" is permitted before the broader
     * "/users/**" Administrator rule).
     */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me() {
        return ResponseEntity.ok(userManagementService.getById(CurrentUser.getCurrentUserId()));
    }

    @GetMapping
    public ResponseEntity<PageResponse<UserResponse>> list(@RequestParam(required = false) String search, Pageable pageable) {
        return ResponseEntity.ok(userManagementService.search(search, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> get(@PathVariable UUID id) {
        return ResponseEntity.ok(userManagementService.getById(id));
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        return ResponseEntity.status(201).body(userManagementService.createUser(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> update(@PathVariable UUID id, @Valid @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(userManagementService.updateUser(id, request));
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable UUID id) {
        userManagementService.deactivateUser(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(@PathVariable UUID id) {
        String tempPassword = userManagementService.resetPassword(id);
        return ResponseEntity.ok(Map.of("temporaryPassword", tempPassword));
    }
}
