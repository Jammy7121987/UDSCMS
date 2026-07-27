package ke.university.udscms.notification.controller;

import ke.university.udscms.common.dto.PageResponse;
import ke.university.udscms.notification.entity.Notification;
import ke.university.udscms.notification.repository.NotificationRepository;
import ke.university.udscms.notification.service.NotificationService;
import ke.university.udscms.security.CurrentUser;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * UDSCMS-009 Section 14 â€” Notification API.
 */
@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final NotificationService notificationService;

    public NotificationController(NotificationRepository notificationRepository, NotificationService notificationService) {
        this.notificationRepository = notificationRepository;
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<Notification>> list(Pageable pageable) {
        UUID userId = CurrentUser.getCurrentUserId();
        return ResponseEntity.ok(PageResponse.from(notificationRepository.findByUserIdOrderBySentDateDesc(userId, pageable)));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<Long> unreadCount() {
        return ResponseEntity.ok(notificationRepository.countByUserIdAndReadStatusFalse(CurrentUser.getCurrentUserId()));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<Void> markRead(@PathVariable UUID id) {
        notificationService.markRead(id, CurrentUser.getCurrentUserId());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        notificationService.delete(id, CurrentUser.getCurrentUserId());
        return ResponseEntity.noContent().build();
    }
}
