package ke.university.udscms.authentication.service;

import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.authentication.dto.*;
import ke.university.udscms.authentication.entity.PasswordHistory;
import ke.university.udscms.authentication.entity.RefreshToken;
import ke.university.udscms.authentication.entity.UserAccount;
import ke.university.udscms.authentication.repository.PasswordHistoryRepository;
import ke.university.udscms.authentication.repository.RefreshTokenRepository;
import ke.university.udscms.authentication.repository.UserAccountRepository;
import ke.university.udscms.common.exception.AuthenticationException;
import ke.university.udscms.common.exception.ValidationException;
import ke.university.udscms.security.JwtProvider;
import ke.university.udscms.security.SecurityProperties;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

/**
 * Implements Module A â€” Authentication (UDSCMS-003 FR-001..FR-006) and
 * UC-001/UC-002 (UDSCMS-004). Enforces account lockout after five
 * consecutive failed attempts (FR-003, BR-010) and records every login
 * attempt to the audit trail (FR-068).
 */
@Service
public class AuthenticationService {

    private final UserAccountRepository userAccountRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordHistoryRepository passwordHistoryRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final SecurityProperties securityProperties;
    private final AuditService auditService;

    public AuthenticationService(UserAccountRepository userAccountRepository,
                                  RefreshTokenRepository refreshTokenRepository,
                                  PasswordHistoryRepository passwordHistoryRepository,
                                  PasswordEncoder passwordEncoder,
                                  JwtProvider jwtProvider,
                                  SecurityProperties securityProperties,
                                  AuditService auditService) {
        this.userAccountRepository = userAccountRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordHistoryRepository = passwordHistoryRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtProvider = jwtProvider;
        this.securityProperties = securityProperties;
        this.auditService = auditService;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        UserAccount user = userAccountRepository.findByUsernameAndDeletedFalse(request.username())
                .orElse(null);

        if (user == null) {
            auditService.recordForUser(null, "AUTHENTICATION", "LOGIN_FAILED", "USER_ACCOUNT", null, null, null);
            throw new AuthenticationException("Invalid username or password.");
        }

        if (user.isAccountLocked()) {
            auditService.record("AUTHENTICATION", "LOGIN_BLOCKED_ACCOUNT_LOCKED", "USER_ACCOUNT", user.getUserId());
            throw new AuthenticationException("Account is locked due to multiple failed login attempts. Try again later.");
        }

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new AuthenticationException("Account is inactive. Contact the administrator.");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            registerFailedAttempt(user);
            throw new AuthenticationException("Invalid username or password.");
        }

        // Successful login: reset failed attempts, record last login
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLogin(LocalDateTime.now());
        userAccountRepository.save(user);

        String accessToken = jwtProvider.generateAccessToken(user);
        String refreshTokenValue = generateRefreshToken(user);

        auditService.record("AUTHENTICATION", "LOGIN_SUCCESS", "USER_ACCOUNT", user.getUserId());

        List<String> roles = user.getRoles().stream().map(r -> r.getRoleName()).toList();
        return new LoginResponse(
                accessToken,
                refreshTokenValue,
                jwtProvider.getAccessTokenExpirySeconds(),
                new LoginResponse.UserSummary(user.getUserId(), user.getFullName(), user.getUsername(), roles)
        );
    }

    @Transactional
    public LoginResponse refresh(RefreshTokenRequest request) {
        String tokenHash = hash(request.refreshToken());
        RefreshToken stored = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new AuthenticationException("Invalid or expired refresh token."));

        if (!stored.isValid()) {
            throw new AuthenticationException("Invalid or expired refresh token.");
        }

        UserAccount user = userAccountRepository.findById(stored.getUserId())
                .orElseThrow(() -> new AuthenticationException("User no longer exists."));

        // Rotate refresh token
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);
        String newRefreshToken = generateRefreshToken(user);

        String accessToken = jwtProvider.generateAccessToken(user);
        List<String> roles = user.getRoles().stream().map(r -> r.getRoleName()).toList();

        return new LoginResponse(
                accessToken,
                newRefreshToken,
                jwtProvider.getAccessTokenExpirySeconds(),
                new LoginResponse.UserSummary(user.getUserId(), user.getFullName(), user.getUsername(), roles)
        );
    }

    @Transactional
    public void logout(String refreshTokenValue, UUID userId) {
        if (refreshTokenValue != null) {
            refreshTokenRepository.findByTokenHash(hash(refreshTokenValue))
                    .ifPresent(rt -> {
                        rt.setRevoked(true);
                        refreshTokenRepository.save(rt);
                    });
        }
        auditService.record("AUTHENTICATION", "LOGOUT", "USER_ACCOUNT", userId);
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new AuthenticationException("User not found."));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ValidationException("Current password is incorrect.");
        }

        List<PasswordHistory> history = passwordHistoryRepository.findTop5ByUserIdOrderByCreatedAtDesc(userId);
        boolean reused = history.stream()
                .anyMatch(h -> passwordEncoder.matches(request.newPassword(), h.getPasswordHash()));
        if (reused) {
            throw new ValidationException("You cannot reuse one of your last "
                    + securityProperties.getPasswordPolicy().getHistoryCount() + " passwords.");
        }

        String newHash = passwordEncoder.encode(request.newPassword());

        PasswordHistory ph = new PasswordHistory();
        ph.setUserId(userId);
        ph.setPasswordHash(user.getPasswordHash());
        passwordHistoryRepository.save(ph);

        user.setPasswordHash(newHash);
        user.setPasswordChangedAt(LocalDateTime.now());
        userAccountRepository.save(user);

        auditService.record("AUTHENTICATION", "PASSWORD_CHANGED", "USER_ACCOUNT", userId);
    }

    private void registerFailedAttempt(UserAccount user) {
        int attempts = (user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts()) + 1;
        user.setFailedLoginAttempts(attempts);

        int maxAttempts = securityProperties.getAccountLockout().getMaxFailedAttempts();
        if (attempts >= maxAttempts) {
            user.setLockedUntil(LocalDateTime.now()
                    .plusMinutes(securityProperties.getAccountLockout().getLockoutDurationMinutes()));
            auditService.record("AUTHENTICATION", "ACCOUNT_LOCKED", "USER_ACCOUNT", user.getUserId());
        }
        userAccountRepository.save(user);
        auditService.record("AUTHENTICATION", "LOGIN_FAILED", "USER_ACCOUNT", user.getUserId());
    }

    private String generateRefreshToken(UserAccount user) {
        String raw = UUID.randomUUID() + "." + UUID.randomUUID();
        RefreshToken token = new RefreshToken();
        token.setUserId(user.getUserId());
        token.setTokenHash(hash(raw));
        token.setExpiresAt(LocalDateTime.now().plusSeconds(jwtProvider.getRefreshTokenExpirySeconds()));
        refreshTokenRepository.save(token);
        return raw;
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(digest.digest(value.getBytes()));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
