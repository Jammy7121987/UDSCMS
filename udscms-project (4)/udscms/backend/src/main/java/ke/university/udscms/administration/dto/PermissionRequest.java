package ke.university.udscms.administration.dto;

import jakarta.validation.constraints.NotBlank;

public record PermissionRequest(
        @NotBlank(message = "Permission name is required") String permissionName,
        String description
) {
}
