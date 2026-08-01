package ke.university.udscms.administration.dto;

import java.util.UUID;

public record PermissionResponse(
        UUID id,
        String permissionName,
        String description,
        long assignedRoleCount
) {
}
