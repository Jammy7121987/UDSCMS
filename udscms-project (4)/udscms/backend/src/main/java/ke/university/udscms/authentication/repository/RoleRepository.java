package ke.university.udscms.authentication.repository;

import ke.university.udscms.authentication.entity.Role;
import ke.university.udscms.authentication.entity.RoleName;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {
    Optional<Role> findByRoleName(String roleName);

    default Optional<Role> findByRoleName(RoleName roleName) {
        return findByRoleName(roleName.name());
    }

    boolean existsByRoleName(String roleName);

    @Query("SELECT r FROM Role r WHERE :search IS NULL OR LOWER(r.roleName) LIKE LOWER(CONCAT('%', :search, '%')) " +
           "OR LOWER(r.description) LIKE LOWER(CONCAT('%', :search, '%'))")
    Page<Role> search(@Param("search") String search, Pageable pageable);

    long countByPermissions_PermissionId(UUID permissionId);
}
