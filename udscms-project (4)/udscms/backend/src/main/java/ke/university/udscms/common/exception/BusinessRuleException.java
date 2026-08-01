package ke.university.udscms.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Raised when a request violates a documented business rule
 * (see UDSCMS-002 Section 10, BR-001 .. BR-012).
 */
public class BusinessRuleException extends ApplicationException {
    public BusinessRuleException(String message) {
        super(message, HttpStatus.UNPROCESSABLE_ENTITY, "BUSINESS_RULE_VIOLATION");
    }
}
