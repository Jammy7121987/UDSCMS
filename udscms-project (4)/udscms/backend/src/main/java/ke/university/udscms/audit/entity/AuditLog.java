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
    @Column(name = "auditid")
    private UUID auditId;

    @Column(name = "userid")
    private UUID userId;

    @Column(name = "module")
    private String module;

    @Column(name = "action", nullable = false)
    private String action;

    @Column(name = "entityname")
    private String entityName;

    @Column(name = "recordid")
    private UUID recordId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "oldvalue", columnDefinition = "jsonb")
    private String oldValue;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "newvalue", columnDefinition = "jsonb")
    private String newValue;

    @Column(name = "ipaddress")
    private String ipAddress;

    @Column(name = "useragent")
    private String userAgent;

    @Column(name = "actiondate")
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
