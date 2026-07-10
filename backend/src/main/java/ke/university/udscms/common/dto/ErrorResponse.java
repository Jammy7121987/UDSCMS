package ke.university.udscms.common.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.List;

/**
 * Standard error response body, matching the contract defined in
 * UDSCMS-009 Section 16 (Standard Error Response).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        String traceId,
        List<FieldError> fieldErrors
) {
    public record FieldError(String field, String message) {
    }

    public static ErrorResponse of(int status, String error, String message, String path, String traceId) {
        return new ErrorResponse(Instant.now(), status, error, message, path, traceId, null);
    }

    public static ErrorResponse of(int status, String error, String message, String path, String traceId,
                                    List<FieldError> fieldErrors) {
        return new ErrorResponse(Instant.now(), status, error, message, path, traceId, fieldErrors);
    }
}
