package ke.university.udscms.workflow.dto;

import jakarta.validation.constraints.NotBlank;

public record WorkflowDefinitionRequest(
        @NotBlank(message = "Workflow name is required") String workflowName
) {
}
