package ke.university.udscms.authentication.entity;

import jakarta.persistence.Access;
import jakarta.persistence.AccessType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import ke.university.udscms.administration.entity.Department;
import ke.university.udscms.common.entity.AuditableEntity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Access(AccessType.FIELD)
@Table(name = "\"USER_ACCOUNT\"")
@Getter
@Setter
@NoArgsConstructor
public class UserAccount extends AuditableEntity {

    @Id
    @Column(name = "\"USERID\"")
    private UUID userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "\"DEPARTMENTID\"")
    private Department department;

    @Column(name = "\"USERNAME\"", nullable = false, unique = true)
    private String username;

    @Column(name = "\"PASSWORDHASH\"", nullable = false)
    private String passwordHash;

    @Column(name = "\"FULLNAME\"", nullable = false)
    private String fullName;

    @Column(name = "\"EMAIL\"", nullable = false, unique = true)
    private String email;

    @Column(name = "\"ACTIVE\"")
    private Boolean active = true;

    @Column(name = "\"FAILEDLOGINATTEMPTS\"")
    private Integer failedLoginAttempts = 0;

    @Column(name = "\"LOCKEDUNTIL\"")
    private LocalDateTime lockedUntil;

    @Column(name = "\"PASSWORDCHANGEDAT\"")
    private LocalDateTime passwordChangedAt;

    @Column(name = "\"LASTLOGIN\"")
    private LocalDateTime lastLogin;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
        name = "\"USER_ROLE\"",
        joinColumns = @JoinColumn(name = "\"USERID\""),
        inverseJoinColumns = @JoinColumn(name = "\"ROLEID\"")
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
        return lockedUntil != null &&
               lockedUntil.isAfter(LocalDateTime.now());
    }
}