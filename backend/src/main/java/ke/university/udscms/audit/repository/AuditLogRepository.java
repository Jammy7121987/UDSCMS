package ke.university.udscms.audit.repository;

import ke.university.udscms.audit.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    @Query("SELECT a FROM AuditLog a WHERE " +
           "(:userId IS NULL OR a.userId = :userId) AND " +
           "(:action IS NULL OR a.action = :action) AND " +
           "(:module IS NULL OR a.module = :module) AND " +
           "(:startDate IS NULL OR a.actionDate >= :startDate) AND " +
           "(:endDate IS NULL OR a.actionDate <= :endDate) " +
           "ORDER BY a.actionDate DESC")
    Page<AuditLog> search(@Param("userId") UUID userId,
                           @Param("action") String action,
                           @Param("module") String module,
                           @Param("startDate") LocalDateTime startDate,
                           @Param("endDate") LocalDateTime endDate,
                           Pageable pageable);
}
