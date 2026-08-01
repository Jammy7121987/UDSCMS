package ke.university.udscms.authentication.entity;

import jakarta.persistence.*;
import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.common.entity.AuditableEntity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * System user account. Maps to USER_ACCOUNT (UDSCMS-010 Section 9).
 * A user may hold one or more roles (UDSCMS-003 FR-004).
 */
@Entity
@Table(name = "USER_ACCOUNT")
@Getter
@Setter
@NoArgsConstructor
public class UserAccount extends AuditableEntity {

    @Id
    @Column(name = "userid")
    private UUID userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "departmentid")
    private Department department;

    @Column(name = "username", nullable = false, unique = true)
    private String username;

    @Column(name = "passwordhash", nullable = false)
    private String passwordHash;

    @Column(name = "fullname", nullable = false)
    private String fullName;

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @Column(name = "active")
    private Boolean active = true;

    @Column(name = "failedloginattempts")
    private Integer failedLoginAttempts = 0;

    @Column(name = "lockeduntil")
    private LocalDateTime lockedUntil;

    @Column(name = "passwordchangedat")
    private LocalDateTime passwordChangedAt;

    @Column(name = "lastlogin")
    private LocalDateTime lastLogin;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "USER_ROLE",
            joinColumns = @JoinColumn(name = "userid"),
            inverseJoinColumns = @JoinColumn(name = "roleid")
    )
    private Set<Role> roles = new HashSet<>();

    @PrePersist
    public void prePersist() {
        if (userId == null) {
            userId = UUID.randomUUID();
        }
        if (passwordChangedAt == null) {
            passwordChangedAt = LocalDateTime.now();
        }
    }

    public boolean isAccountLocked() {
        return lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now());
    }
}
