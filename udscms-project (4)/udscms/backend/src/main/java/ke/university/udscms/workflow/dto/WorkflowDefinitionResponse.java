package ke.university.udscms.workflow.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record WorkflowDefinitionResponse(
        UUID workflowId,
        String workflowName,
        Integer version,
        String status,
        Boolean active,
        LocalDateTime publishedDate,
        List<WorkflowStepResponse> steps
) {
}
