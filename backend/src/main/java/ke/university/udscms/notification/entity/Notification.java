package ke.university.udscms.notification.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * In-system notification (UDSCMS-010 Section 12, FR-052).
 */
@Entity
@Table(name = "NOTIFICATION")
@Getter
@Setter
@NoArgsConstructor
public class Notification {

    @Id
    @Column(name = "NOTIFICATIONID")
    private UUID notificationId;

    @Column(name = "USERID", nullable = false)
    private UUID userId;

    @Column(name = "SUBJECT", nullable = false)
    private String subject;

    @Column(name = "MESSAGE", nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "READSTATUS")
    private Boolean readStatus = false;

    @Column(name = "SENTDATE")
    private LocalDateTime sentDate;

    @PrePersist
    public void prePersist() {
        if (notificationId == null) {
            notificationId = UUID.randomUUID();
        }
        if (sentDate == null) {
            sentDate = LocalDateTime.now();
        }
    }
}
