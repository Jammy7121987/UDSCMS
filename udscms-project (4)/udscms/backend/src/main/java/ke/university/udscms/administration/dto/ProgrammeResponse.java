package ke.university.udscms.administration.dto;

import java.util.UUID;

public record ProgrammeResponse(
        UUID id,
        String programmeCode,
        String programmeName,
        String level,
        Integer duration,
        String status,
        UUID departmentId,
        String departmentName
) {
}
