package ke.university.udscms.administration.dto;

import java.util.List;
import java.util.UUID;

public record RoleResponse(
        UUID id,
        String roleName,
        String description,
        List<String> permissions,
        long assignedUserCount
) {
}
