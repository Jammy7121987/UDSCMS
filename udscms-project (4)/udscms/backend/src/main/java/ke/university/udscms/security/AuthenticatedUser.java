package ke.university.udscms.security;

import java.util.List;
import java.util.UUID;

/**
 * Lightweight authenticated-principal representation carried inside the
 * Spring Security context after JWT validation. Deliberately not a JPA
 * entity so the security layer never triggers lazy-loading or extra
 * queries per request.
 */
public record AuthenticatedUser(UUID userId, String username, String fullName, List<String> roles) {
}
