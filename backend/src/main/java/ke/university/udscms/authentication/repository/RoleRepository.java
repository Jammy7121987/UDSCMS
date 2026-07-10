package ke.university.udscms.authentication.repository;

import ke.university.udscms.authentication.entity.Role;
import ke.university.udscms.authentication.entity.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {
    Optional<Role> findByRoleName(String roleName);

    default Optional<Role> findByRoleName(RoleName roleName) {
        return findByRoleName(roleName.name());
    }
}
