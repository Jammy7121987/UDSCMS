package ke.university.udscms.common.exception;

import org.springframework.http.HttpStatus;

public class WorkflowException extends ApplicationException {
    public WorkflowException(String message) {
        super(message, HttpStatus.UNPROCESSABLE_ENTITY, "WORKFLOW_ERROR");
    }
}
