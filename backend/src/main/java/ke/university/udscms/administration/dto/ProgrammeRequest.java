package ke.university.udscms.administration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record ProgrammeRequest(
        @NotBlank(message = "Programme code is required") String programmeCode,
        @NotBlank(message = "Programme name is required") String programmeName,
        String level,
        Integer duration,
        @NotNull(message = "Department is required") UUID departmentId
) {
}
