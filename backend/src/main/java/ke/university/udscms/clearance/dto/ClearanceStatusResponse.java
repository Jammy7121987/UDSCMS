package ke.university.udscms.clearance.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ClearanceStatusResponse(
        UUID requestId,
        String registrationNumber,
        String studentName,
        String currentState,
        int progress,
        String status,
        LocalDateTime requestDate,
        LocalDateTime completedDate,
        List<TaskStatus> tasks
) {
    public record TaskStatus(String departmentName, String stepStatus, String remarks) {
    }
}
