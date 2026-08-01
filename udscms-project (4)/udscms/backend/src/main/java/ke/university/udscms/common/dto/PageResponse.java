package ke.university.udscms.common.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Standard paginated response envelope used across list endpoints
 * (NFR requires pagination on all list endpoints - UDSCMS-011 Section 20).
 */
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last
) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast()
        );
    }
}
