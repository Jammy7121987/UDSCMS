package ke.university.udscms.administration.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String username,
        String fullName,
        String email,
        String departmentName,
        List<String> roles,
        boolean active,
        LocalDateTime lastLogin
) {
}
