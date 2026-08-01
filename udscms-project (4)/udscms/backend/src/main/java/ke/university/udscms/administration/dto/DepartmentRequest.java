package ke.university.udscms.administration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record DepartmentRequest(
        @NotBlank(message = "Department code is required") String departmentCode,
        @NotBlank(message = "Department name is required") String departmentName,
        @NotNull(message = "School is required") UUID schoolId
) {
}
