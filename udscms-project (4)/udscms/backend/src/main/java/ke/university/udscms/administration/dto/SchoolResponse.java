package ke.university.udscms.administration.dto;

import java.util.UUID;

public record SchoolResponse(
        UUID id,
        String schoolCode,
        String schoolName,
        String status
) {
}
