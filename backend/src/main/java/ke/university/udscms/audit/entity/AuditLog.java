package ke.university.udscms.audit.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Immutable audit record (UDSCMS-010 Section 13, UDSCMS-013 Section 15).
 * Every workflow action, login, approval, import, and configuration
 * change is recorded here. Records are never updated or deleted.
 */
@Entity
@Table(name = "AUDIT_LOG")
@Getter
@Setter
@NoArgsConstructor
public class AuditLog {

    @Id
    @Column(name = "AUDITID")
    private UUID auditId;

    @Column(name = "USERID")
    private UUID userId;

    @Column(name = "MODULE")
    private String module;

    @Column(name = "ACTION", nullable = false)
    private String action;

    @Column(name = "ENTITYNAME")
    private String entityName;

    @Column(name = "RECORDID")
    private UUID recordId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "OLDVALUE", columnDefinition = "jsonb")
    private String oldValue;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "NEWVALUE", columnDefinition = "jsonb")
    private String newValue;

    @Column(name = "IPADDRESS")
    private String ipAddress;

    @Column(name = "USERAGENT")
    private String userAgent;

    @Column(name = "ACTIONDATE")
    private LocalDateTime actionDate;

    @PrePersist
    public void prePersist() {
        if (auditId == null) {
            auditId = UUID.randomUUID();
        }
        if (actionDate == null) {
            actionDate = LocalDateTime.now();
        }
    }
}
