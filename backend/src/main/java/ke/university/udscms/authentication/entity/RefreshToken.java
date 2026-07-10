package ke.university.udscms.authentication.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "REFRESH_TOKEN")
@Getter
@Setter
@NoArgsConstructor
public class RefreshToken {

    @Id
    @Column(name = "REFRESHTOKENID")
    private UUID refreshTokenId;

    @Column(name = "USERID", nullable = false)
    private UUID userId;

    @Column(name = "TOKENHASH", nullable = false)
    private String tokenHash;

    @Column(name = "EXPIRESAT", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "REVOKED")
    private Boolean revoked = false;

    @Column(name = "CREATEDAT")
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (refreshTokenId == null) {
            refreshTokenId = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public boolean isValid() {
        return !Boolean.TRUE.equals(revoked) && expiresAt.isAfter(LocalDateTime.now());
    }
}
