package ke.university.udscms.administration.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public record CreateUserRequest(
        @NotBlank(message = "Username is required") String username,
        @NotBlank(message = "Full name is required") String fullName,
        @Email(message = "A valid email is required") @NotBlank String email,
        UUID departmentId,
        @NotEmpty(message = "At least one role must be assigned") List<String> roles
) {
}
