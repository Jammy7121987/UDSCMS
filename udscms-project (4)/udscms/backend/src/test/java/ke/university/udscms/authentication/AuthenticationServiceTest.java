package ke.university.udscms.authentication;

import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.authentication.dto.LoginRequest;
import ke.university.udscms.authentication.dto.LoginResponse;
import ke.university.udscms.authentication.entity.Role;
import ke.university.udscms.authentication.entity.UserAccount;
import ke.university.udscms.authentication.repository.PasswordHistoryRepository;
import ke.university.udscms.authentication.repository.RefreshTokenRepository;
import ke.university.udscms.authentication.repository.UserAccountRepository;
import ke.university.udscms.authentication.service.AuthenticationService;
import ke.university.udscms.common.exception.AuthenticationException;
import ke.university.udscms.security.JwtProvider;
import ke.university.udscms.security.SecurityProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for Module A — Authentication (UDSCMS-003 FR-001..FR-006).
 */
@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock private UserAccountRepository userAccountRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private PasswordHistoryRepository passwordHistoryRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtProvider jwtProvider;
    @Mock private AuditService auditService;

    private SecurityProperties securityProperties;
    private AuthenticationService authenticationService;

    @BeforeEach
    void setUp() {
        securityProperties = new SecurityProperties();
        securityProperties.setJwt(new SecurityProperties.Jwt());
        securityProperties.setAccountLockout(new SecurityProperties.AccountLockout());
        securityProperties.setPasswordPolicy(new SecurityProperties.PasswordPolicy());

        authenticationService = new AuthenticationService(
                userAccountRepository, refreshTokenRepository, passwordHistoryRepository,
                passwordEncoder, jwtProvider, securityProperties, auditService);
    }

    private UserAccount buildUser() {
        UserAccount user = new UserAccount();
        user.setUserId(UUID.randomUUID());
        user.setUsername("jdoe");
        user.setPasswordHash("hashed");
        user.setFullName("Jane Doe");
        user.setEmail("jane@udscms.ac.ke");
        user.setActive(true);
        user.setFailedLoginAttempts(0);
        Role role = new Role();
        role.setRoleId(UUID.randomUUID());
        role.setRoleName("STUDENT");
        user.setRoles(Set.of(role));
        return user;
    }

    @Test
    void loginSucceedsWithValidCredentials() {
        UserAccount user = buildUser();
        when(userAccountRepository.findByUsernameAndDeletedFalse("jdoe")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Password123!", "hashed")).thenReturn(true);
        when(jwtProvider.generateAccessToken(user)).thenReturn("access-token");
        when(jwtProvider.getAccessTokenExpirySeconds()).thenReturn(3600L);
        when(jwtProvider.getRefreshTokenExpirySeconds()).thenReturn(604800L);

        LoginResponse response = authenticationService.login(new LoginRequest("jdoe", "Password123!"));

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.user().username()).isEqualTo("jdoe");
        verify(userAccountRepository).save(user);
        assertThat(user.getFailedLoginAttempts()).isZero();
    }

    @Test
    void loginFailsWithInvalidPasswordAndIncrementsFailedAttempts() {
        UserAccount user = buildUser();
        when(userAccountRepository.findByUsernameAndDeletedFalse("jdoe")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authenticationService.login(new LoginRequest("jdoe", "wrong")))
                .isInstanceOf(AuthenticationException.class);

        assertThat(user.getFailedLoginAttempts()).isEqualTo(1);
        verify(userAccountRepository).save(user);
    }

    @Test
    void accountLocksAfterMaxFailedAttempts() {
        UserAccount user = buildUser();
        user.setFailedLoginAttempts(4); // one more failure should trigger lockout (max = 5)
        when(userAccountRepository.findByUsernameAndDeletedFalse("jdoe")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThatThrownBy(() -> authenticationService.login(new LoginRequest("jdoe", "wrong")))
                .isInstanceOf(AuthenticationException.class);

        assertThat(user.getFailedLoginAttempts()).isEqualTo(5);
        assertThat(user.isAccountLocked()).isTrue();
    }

    @Test
    void loginRejectsLockedAccountRegardlessOfPassword() {
        UserAccount user = buildUser();
        user.setLockedUntil(java.time.LocalDateTime.now().plusMinutes(10));
        when(userAccountRepository.findByUsernameAndDeletedFalse("jdoe")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authenticationService.login(new LoginRequest("jdoe", "whatever")))
                .isInstanceOf(AuthenticationException.class)
                .hasMessageContaining("locked");

        verify(passwordEncoder, never()).matches(anyString(), anyString());
    }

    @Test
    void loginRejectsUnknownUsername() {
        when(userAccountRepository.findByUsernameAndDeletedFalse("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authenticationService.login(new LoginRequest("ghost", "pw")))
                .isInstanceOf(AuthenticationException.class);
    }
}
