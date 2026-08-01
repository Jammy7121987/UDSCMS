package ke.university.udscms.student.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public record CohortRequest(
        @NotBlank(message = "Academic year is required") String academicYear,
        @NotBlank(message = "Graduation name is required") String graduationName,
        LocalDate graduationDate,
        LocalDate clearanceOpenDate,
        LocalDate clearanceCloseDate
) {
}
