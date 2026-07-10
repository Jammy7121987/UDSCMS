package ke.university.udscms.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "udscms.security")
public class SecurityProperties {

    @NestedConfigurationProperty
    private Jwt jwt = new Jwt();

    @NestedConfigurationProperty
    private AccountLockout accountLockout = new AccountLockout();

    @NestedConfigurationProperty
    private PasswordPolicy passwordPolicy = new PasswordPolicy();

    public Jwt getJwt() {
        return jwt;
    }

    public void setJwt(Jwt jwt) {
        this.jwt = jwt;
    }

    public AccountLockout getAccountLockout() {
        return accountLockout;
    }

    public void setAccountLockout(AccountLockout accountLockout) {
        this.accountLockout = accountLockout;
    }

    public PasswordPolicy getPasswordPolicy() {
        return passwordPolicy;
    }

    public void setPasswordPolicy(PasswordPolicy passwordPolicy) {
        this.passwordPolicy = passwordPolicy;
    }

    public static class Jwt {
        private String secret;
        private long accessTokenExpirySeconds = 3600;
        private long refreshTokenExpirySeconds = 604800;

        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public long getAccessTokenExpirySeconds() { return accessTokenExpirySeconds; }
        public void setAccessTokenExpirySeconds(long v) { this.accessTokenExpirySeconds = v; }
        public long getRefreshTokenExpirySeconds() { return refreshTokenExpirySeconds; }
        public void setRefreshTokenExpirySeconds(long v) { this.refreshTokenExpirySeconds = v; }
    }

    public static class AccountLockout {
        private int maxFailedAttempts = 5;
        private int lockoutDurationMinutes = 30;

        public int getMaxFailedAttempts() { return maxFailedAttempts; }
        public void setMaxFailedAttempts(int v) { this.maxFailedAttempts = v; }
        public int getLockoutDurationMinutes() { return lockoutDurationMinutes; }
        public void setLockoutDurationMinutes(int v) { this.lockoutDurationMinutes = v; }
    }

    public static class PasswordPolicy {
        private int minLength = 12;
        private int historyCount = 5;
        private int expiryDays = 180;

        public int getMinLength() { return minLength; }
        public void setMinLength(int v) { this.minLength = v; }
        public int getHistoryCount() { return historyCount; }
        public void setHistoryCount(int v) { this.historyCount = v; }
        public int getExpiryDays() { return expiryDays; }
        public void setExpiryDays(int v) { this.expiryDays = v; }
    }
}
