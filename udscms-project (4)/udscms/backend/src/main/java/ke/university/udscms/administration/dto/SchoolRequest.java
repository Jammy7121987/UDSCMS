package ke.university.udscms.administration.dto;

import jakarta.validation.constraints.NotBlank;

public record SchoolRequest(
        @NotBlank(message = "School code is required") String schoolCode,
        @NotBlank(message = "School name is required") String schoolName
) {
}
