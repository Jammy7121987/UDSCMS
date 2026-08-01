package ke.university.udscms.reporting.dto;

import java.util.List;

public record AuditSummaryResponse(
        long totalEvents,
        long eventsLast24Hours,
        List<ModuleCount> eventsByModule
) {
    public record ModuleCount(String module, long count) {
    }
}
