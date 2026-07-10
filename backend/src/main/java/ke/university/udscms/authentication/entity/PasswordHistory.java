package ke.university.udscms.authentication.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "PASSWORD_HISTORY")
@Getter
@Setter
@NoArgsConstructor
public class PasswordHistory {

    @Id
    @Column(name = "PASSWORDHISTORYID")
    private UUID passwordHistoryId;

    @Column(name = "USERID", nullable = false)
    private UUID userId;

    @Column(name = "PASSWORDHASH", nullable = false)
    private String passwordHash;

    @Column(name = "CREATEDAT")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (passwordHistoryId == null) {
            passwordHistoryId = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
