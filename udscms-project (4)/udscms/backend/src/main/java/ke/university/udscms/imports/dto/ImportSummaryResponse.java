package ke.university.udscms.imports.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ImportSummaryResponse(
        UUID batchId,
        String fileName,
        int totalRecords,
        int successfulRecords,
        int failedRecords,
        LocalDateTime importedDate,
        List<ImportRowError> errors
) {
    public record ImportRowError(int rowNumber, String message) {
    }
}
