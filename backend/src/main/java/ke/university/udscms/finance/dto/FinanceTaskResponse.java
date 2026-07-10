package ke.university.udscms.finance.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record FinanceTaskResponse(
        UUID taskId,
        String registrationNumber,
        String studentName,
        BigDecimal outstandingBalance,
        String currency,
        String status,
        LocalDateTime assignedDate
) {
}
