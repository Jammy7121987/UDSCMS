package ke.university.udscms.clearance.dto;

import jakarta.validation.constraints.NotBlank;

public record SubmitClearanceRequest(
        @NotBlank(message = "Registration number is required") String registrationNumber
) {
}
