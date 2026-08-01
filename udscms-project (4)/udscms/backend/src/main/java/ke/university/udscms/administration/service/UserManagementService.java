package ke.university.udscms.administration.service;

import ke.university.udscms.administration.dto.CreateUserRequest;
import ke.university.udscms.administration.dto.UpdateUserRequest;
import ke.university.udscms.administration.dto.UserResponse;
import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.administration.repository.DepartmentRepository;
import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.authentication.entity.Role;
import ke.university.udscms.authentication.entity.UserAccount;
import ke.university.udscms.authentication.repository.RoleRepository;
import ke.university.udscms.authentication.repository.UserAccountRepository;
import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.common.exception.EntityNotFoundException;
import ke.university.udscms.common.exception.ValidationException;
import ke.university.udscms.notification.service.NotificationService;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * FR-061 (Manage Users), FR-062 (Manage Roles), FR-067 (Manage Password
 * Policies) and UC-018 (Manage Users).
 */
@Service
public class UserManagementService {

    private static final String TEMP_PASSWORD_CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%";
    private final SecureRandom random = new SecureRandom();

    private final UserAccountRepository userAccountRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public UserManagementService(UserAccountRepository userAccountRepository,
                                  RoleRepository roleRepository,
                                  DepartmentRepository departmentRepository,
                                  PasswordEncoder passwordEncoder,
                                  AuditService auditService,
                                  NotificationService notificationService) {
        this.userAccountRepository = userAccountRepository;
        this.roleRepository = roleRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        if (userAccountRepository.existsByUsername(request.username())) {
            throw new ValidationException("Username already exists.");
        }
        if (userAccountRepository.existsByEmail(request.email())) {
            throw new ValidationException("Email already in use.");
        }

        UserAccount user = new UserAccount();
        user.setUsername(request.username());
        user.setFullName(request.fullName());
        user.setEmail(request.email());
        user.setActive(true);

        if (request.departmentId() != null) {
            Department department = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new EntityNotFoundException("Department", request.departmentId()));
            user.setDepartment(department);
        }

        user.setRoles(resolveRoles(request.roles()));

        String tempPassword = generateTemporaryPassword();
        user.setPasswordHash(passwordEncoder.encode(tempPassword));

        userAccountRepository.save(user);
        auditService.record("ADMINISTRATION", "USER_CREATED", "USER_ACCOUNT", user.getUserId());

        notificationService.notifyUser(user.getUserId(), "Welcome to UDSCMS",
                "Your account has been created. Username: " + user.getUsername()
                        + ". Temporary password: " + tempPassword
                        + ". Please log in and change your password immediately.");

        return toResponse(user);
    }

    @Transactional
    public UserResponse updateUser(UUID userId, UpdateUserRequest request) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));

        user.setFullName(request.fullName());
        user.setEmail(request.email());
        user.setActive(request.active());

        if (request.departmentId() != null) {
            Department department = departmentRepository.findById(request.departmentId())
                    .orElseThrow(() -> new EntityNotFoundException("Department", request.departmentId()));
            user.setDepartment(department);
        } else {
            user.setDepartment(null);
        }

        user.setRoles(resolveRoles(request.roles()));
        userAccountRepository.save(user);
        auditService.record("ADMINISTRATION", "USER_UPDATED", "USER_ACCOUNT", userId);
        return toResponse(user);
    }

    @Transactional
    public void deactivateUser(UUID userId) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));
        user.setActive(false);
        userAccountRepository.save(user);
        auditService.record("ADMINISTRATION", "USER_DEACTIVATED", "USER_ACCOUNT", userId);
    }

    @Transactional
    public String resetPassword(UUID userId) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));
        String tempPassword = generateTemporaryPassword();
        user.setPasswordHash(passwordEncoder.encode(tempPassword));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        userAccountRepository.save(user);

        auditService.record("ADMINISTRATION", "PASSWORD_RESET_BY_ADMIN", "USER_ACCOUNT", userId);
        notificationService.notifyUser(userId, "Password Reset",
                "Your password has been reset by an administrator. Temporary password: " + tempPassword);
        return tempPassword;
    }

    public PageResponse<UserResponse> search(String search, Pageable pageable) {
        return PageResponse.from(userAccountRepository.search(search, pageable).map(this::toResponse));
    }

    public UserResponse getById(UUID userId) {
        return toResponse(userAccountRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User", userId)));
    }

    private Set<Role> resolveRoles(List<String> roleNames) {
        return roleNames.stream()
                .map(name -> roleRepository.findByRoleName(name)
                        .orElseThrow(() -> new ValidationException("Unknown role: " + name)))
                .collect(Collectors.toSet());
    }

    private String generateTemporaryPassword() {
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            sb.append(TEMP_PASSWORD_CHARS.charAt(random.nextInt(TEMP_PASSWORD_CHARS.length())));
        }
        return sb.toString();
    }

    private UserResponse toResponse(UserAccount user) {
        return new UserResponse(
                user.getUserId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getDepartment() != null ? user.getDepartment().getDepartmentName() : null,
                user.getRoles().stream().map(Role::getRoleName).sorted().collect(Collectors.toList()),
                Boolean.TRUE.equals(user.getActive()),
                user.getLastLogin()
        );
    }
}
