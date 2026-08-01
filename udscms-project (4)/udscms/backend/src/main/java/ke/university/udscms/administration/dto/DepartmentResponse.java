package ke.university.udscms.administration.dto;

import java.util.UUID;

public record DepartmentResponse(
        UUID id,
        String departmentCode,
        String departmentName,
        String status,
        UUID schoolId,
        String schoolName
) {
}
