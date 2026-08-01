package ke.university.udscms.reporting.dto;

import java.util.UUID;

public record DepartmentPerformanceResponse(
        UUID departmentId,
        String departmentName,
        long approvedCount,
        long rejectedCount,
        long pendingCount
) {
}
