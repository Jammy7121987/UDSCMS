package ke.university.udscms.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Root of the UDSCMS exception hierarchy (UDSCMS-011 Section 12).
 * Every application-level exception carries an HTTP status so the
 * global exception handler can produce a standardized API response.
 */
public class ApplicationException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    public ApplicationException(String message, HttpStatus status, String errorCode) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
