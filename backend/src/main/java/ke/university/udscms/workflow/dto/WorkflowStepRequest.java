package ke.university.udscms.workflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record WorkflowStepRequest(
        @NotNull(message = "Department is required") UUID departmentId,
        @NotBlank(message = "Step name is required") String stepName,
        @NotNull @Positive(message = "Sequence number must be positive") Integer sequenceNo,
        Integer parallelGroup,
        boolean required,
        @NotNull @Positive(message = "SLA hours must be positive") Integer slaHours
) {
}
