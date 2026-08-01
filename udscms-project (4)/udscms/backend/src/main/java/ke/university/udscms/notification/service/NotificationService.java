package ke.university.udscms.notification.service;

import ke.university.udscms.audit.service.AuditService;
import ke.university.udscms.authentication.entity.UserAccount;
import ke.university.udscms.authentication.repository.UserAccountRepository;
import ke.university.udscms.notification.entity.Notification;
import ke.university.udscms.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * SUC-005 "Send Notification" (UDSCMS-004 architect's review). Implements
 * FR-051 (email), FR-052 (in-app), and the workflow notification events
 * catalogued in UDSCMS-008 Section 16. Email failures are retried and
 * logged rather than failing the triggering business transaction
 * (UDSCMS-008 Section 19 "Notification failure: Retry and log failure").
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final UserAccountRepository userAccountRepository;
    private final JavaMailSender mailSender;
    private final AuditService auditService;

    public NotificationService(NotificationRepository notificationRepository,
                                UserAccountRepository userAccountRepository,
                                JavaMailSender mailSender,
                                AuditService auditService) {
        this.notificationRepository = notificationRepository;
        this.userAccountRepository = userAccountRepository;
        this.mailSender = mailSender;
        this.auditService = auditService;
    }

    @Transactional
    public void notifyUser(UUID userId, String subject, String message) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setSubject(subject);
        notification.setMessage(message);
        notificationRepository.save(notification);

        sendEmailAsync(userId, subject, message);
    }

    @Async
    public void sendEmailAsync(UUID userId, String subject, String message) {
        userAccountRepository.findById(userId).ifPresent(user -> sendEmail(user, subject, message));
    }

    @Retryable(retryFor = Exception.class, maxAttempts = 3, backoff = @Backoff(delay = 2000, multiplier = 2))
    protected void sendEmail(UserAccount user, String subject, String message) {
        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            mail.setTo(user.getEmail());
            mail.setSubject(subject);
            mail.setText(message);
            mailSender.send(mail);
        } catch (Exception e) {
            log.warn("Failed to send email notification to {} (will retry): {}", user.getEmail(), e.getMessage());
            throw e;
        }
    }

    @Transactional
    public void markRead(UUID notificationId, UUID userId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getUserId().equals(userId)) {
                n.setReadStatus(true);
                notificationRepository.save(n);
                auditService.record("NOTIFICATION", "NOTIFICATION_READ", "NOTIFICATION", notificationId);
            }
        });
    }

    @Transactional
    public void delete(UUID notificationId, UUID userId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getUserId().equals(userId)) {
                notificationRepository.deleteById(notificationId);
                auditService.record("NOTIFICATION", "NOTIFICATION_DELETED", "NOTIFICATION", notificationId);
            }
        });
    }
}
