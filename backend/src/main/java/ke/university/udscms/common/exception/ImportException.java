package ke.university.udscms.common.exception;

import org.springframework.http.HttpStatus;

public class ImportException extends ApplicationException {
    public ImportException(String message) {
        super(message, HttpStatus.BAD_REQUEST, "IMPORT_ERROR");
    }
}
