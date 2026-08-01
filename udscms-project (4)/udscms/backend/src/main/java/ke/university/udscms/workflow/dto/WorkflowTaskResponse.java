package ke.university.udscms.workflow.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record WorkflowTaskResponse(
        UUID taskId,
        String registrationNumber,
        String studentName,
        String programmeName,
        String departmentName,
        String status,
        LocalDateTime assignedDate,
        Integer slaHours
) {
}
