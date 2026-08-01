package ke.university.udscms.workflow.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

public record BulkTaskRequest(
        @NotEmpty(message = "At least one task ID must be provided") List<UUID> taskIds,
        String remarks
) {
}
