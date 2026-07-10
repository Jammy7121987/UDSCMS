package ke.university.udscms.notification.repository;

import ke.university.udscms.notification.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    Page<Notification> findByUserIdOrderBySentDateDesc(UUID userId, Pageable pageable);
    long countByUserIdAndReadStatusFalse(UUID userId);
}
