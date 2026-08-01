package ke.university.udscms.reporting.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record ClearanceReportResponse(
        UUID requestId,
        String registrationNumber,
        String studentName,
        String cohortName,
        String currentState,
        Integer progress,
        String status,
        LocalDateTime requestDate,
        LocalDateTime completedDate
) {
}
