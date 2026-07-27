package ke.university.udscms.audit.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import ke.university.udscms.audit.entity.AuditLog;
import ke.university.udscms.audit.repository.AuditLogRepository;
import ke.university.udscms.security.CurrentUser;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.UUID;

/**
 * SUC-006 "Write Audit Log" â€” the internal system use case identified in
 * the UDSCMS-004 architect's review. Every workflow action, approval,
 * import, login, and configuration change is written here as an
 * immutable record (UDSCMS-013 Section 15).
 * <p>
 * Writes run in their own transaction (REQUIRES_NEW) so a rollback of the
 * business operation never discards the audit trail of the attempt.
 */
@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public AuditService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String module, String action, String entityName, UUID recordId,
                        Object oldValue, Object newValue) {
        AuditLog log = new AuditLog();
        log.setUserId(CurrentUser.getCurrentUserId());
        log.setModule(module);
        log.setAction(action);
        log.setEntityName(entityName);
        log.setRecordId(recordId);
        log.setOldValue(toJson(oldValue));
        log.setNewValue(toJson(newValue));

        HttpServletRequest request = currentRequest();
        if (request != null) {
            log.setIpAddress(extractClientIp(request));
            log.setUserAgent(request.getHeader("User-Agent"));
        }
        auditLogRepository.save(log);
    }

    public void record(String module, String action, String entityName, UUID recordId) {
        record(module, action, entityName, recordId, null, null);
    }

    /** Explicit-user variant for events raised outside an authenticated request, e.g. failed logins. */
    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordForUser(UUID userId, String module, String action, String entityName, UUID recordId,
                               String ipAddress, String userAgent) {
        AuditLog log = new AuditLog();
        log.setUserId(userId);
        log.setModule(module);
        log.setAction(action);
        log.setEntityName(entityName);
        log.setRecordId(recordId);
        log.setIpAddress(ipAddress);
        log.setUserAgent(userAgent);
        auditLogRepository.save(log);
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "\"[unserializable]\"";
        }
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
