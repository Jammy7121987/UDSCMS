package ke.university.udscms.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Base class providing the standard audit columns required on every
 * business table per UDSCMS-010 Section 1 (Audit Columns): CreatedAt,
 * CreatedBy, UpdatedAt, UpdatedBy, Deleted, DeletedAt.
 */
@Getter
@Setter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class AuditableEntity {

    @CreatedDate
    @Column(name = "createdat", updatable = false)
    private LocalDateTime createdAt;

    @CreatedBy
    @Column(name = "createdby", updatable = false)
    private UUID createdBy;

    @LastModifiedDate
    @Column(name = "updatedat")
    private LocalDateTime updatedAt;

    @LastModifiedBy
    @Column(name = "updatedby")
    private UUID updatedBy;

    @Column(name = "deleted")
    private Boolean deleted = Boolean.FALSE;

    @Column(name = "deletedat")
    private LocalDateTime deletedAt;
}
