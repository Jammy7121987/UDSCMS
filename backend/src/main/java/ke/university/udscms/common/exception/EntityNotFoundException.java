package ke.university.udscms.common.exception;

import org.springframework.http.HttpStatus;

public class EntityNotFoundException extends ApplicationException {
    public EntityNotFoundException(String entityName, Object identifier) {
        super(entityName + " not found: " + identifier, HttpStatus.NOT_FOUND, "ENTITY_NOT_FOUND");
    }

    public EntityNotFoundException(String message) {
        super(message, HttpStatus.NOT_FOUND, "ENTITY_NOT_FOUND");
    }
}
