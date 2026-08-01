package ke.university.udscms.workflow.dto;

import java.util.UUID;

public record WorkflowStepResponse(
        UUID stepId,
        UUID departmentId,
        String departmentName,
        String stepName,
        Integer sequenceNo,
        Integer parallelGroup,
        Boolean required,
        Integer slaHours
) {
}
