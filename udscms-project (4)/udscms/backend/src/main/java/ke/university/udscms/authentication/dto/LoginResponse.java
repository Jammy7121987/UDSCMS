package ke.university.udscms.authentication.dto;

import java.util.List;
import java.util.UUID;

public record LoginResponse(
        String accessToken,
        String refreshToken,
        long expiresIn,
        UserSummary user
) {
    public record UserSummary(UUID id, String name, String username, List<String> roles) {
    }
}
