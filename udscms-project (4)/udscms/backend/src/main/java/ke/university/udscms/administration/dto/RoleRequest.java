package ke.university.udscms.administration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record RoleRequest(
        @NotBlank(message = "Role name is required") String roleName,
        String description,
        @NotEmpty(message = "At least one permission must be assigned") List<String> permissionNames
) {
}
