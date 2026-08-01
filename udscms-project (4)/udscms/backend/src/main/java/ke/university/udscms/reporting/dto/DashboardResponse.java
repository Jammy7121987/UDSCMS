package ke.university.udscms.reporting.dto;

public record DashboardResponse(
        long totalStudents,
        long activeClearanceRequests,
        long clearedRequests,
        long rejectedRequests,
        long pendingWorkflowTasks,
        long certificatesIssued
) {
}
